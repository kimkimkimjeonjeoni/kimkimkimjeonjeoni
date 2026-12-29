package com.kimkimkimjeonjeoni.domain.order.facade;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.order.component.scheduler.OrderExpirationProcessor;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 이 필요하다. 여러 트랜잭션을 커밋하므로 이 테스트가 만든 데이터는 직접 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class OrderIdempotencyTest {

	private static final int REQUEST_COUNT = 8;
	private static final long PAYMENT_AMOUNT = 13_000L; // 상품 10,000 + 배송비 3,000
	// 다른 데이터와 섞이지 않도록 실제로 없는 셀러 번호를 쓴다
	private static final Long SELLER_ID = 987_654_321L;

	@Autowired
	private OrderFacade orderFacade;
	@Autowired
	private OrderExpirationProcessor orderExpirationProcessor;
	@Autowired
	private TransactionTemplate transactionTemplate;
	@Autowired
	private CustomerRepository customerRepository;
	@Autowired
	private BrandRepository brandRepository;
	@Autowired
	private ProductRepository productRepository;
	@Autowired
	private CartRepository cartRepository;
	@Autowired
	private CartItemRepository cartItemRepository;
	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final ExecutorService executor = Executors.newFixedThreadPool(REQUEST_COUNT);

	private Long customerId;
	private Long brandId;
	private Long productId;
	private Long cartId;
	private Long cartItemId;

	@BeforeEach
	void setUp() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		customerId = customerRepository.save(Customer.create(unique, "password", "회원", unique + "@example.com",
			"010-0000-0000", "서울시")).getId();
		brandId = brandRepository.save(Brand.create("브랜드" + unique, SELLER_ID)).getId();
		Product product = Product.create(SELLER_ID, brandId, 1L, "멱등성 테스트", 10_000, "설명", 100, null);
		product.approve();
		productId = productRepository.save(product).getId();
		cartId = cartRepository.save(Cart.create(customerId)).getId();
		cartItemId = cartItemRepository.save(CartItem.create(cartId, productId, 1)).getId();
	}

	@AfterEach
	void tearDown() {
		executor.shutdownNow();
		jdbcTemplate.update("delete from payments where order_id in (select id from orders where customer_id = ?)",
			customerId);
		jdbcTemplate.update("delete from order_items where order_id in (select id from orders where customer_id = ?)",
			customerId);
		jdbcTemplate.update("delete from orders where customer_id = ?", customerId);
		jdbcTemplate.update("delete from cart_items where cart_id = ?", cartId);
		jdbcTemplate.update("delete from carts where id = ?", cartId);
		jdbcTemplate.update("delete from products where id = ?", productId);
		jdbcTemplate.update("delete from brands where id = ?", brandId);
		jdbcTemplate.update("delete from customers where id = ?", customerId);
	}

	@Test
	@DisplayName("같은 키로 동시에 주문하면 주문은 하나만 만들고 모두 같은 응답을 받는다")
	void sameKeyConcurrently_createsOneOrder() {
		UUID key = UUID.randomUUID();
		CountDownLatch start = new CountDownLatch(1);
		List<CompletableFuture<OrderCreateResponse>> futures = IntStream.range(0, REQUEST_COUNT)
			.mapToObj(i -> CompletableFuture.supplyAsync(() -> {
				await(start);
				return orderFacade.createOrder(customerId, key, request("서울시"));
			}, executor))
			.toList();
		start.countDown();

		List<OrderCreateResponse> responses = futures.stream().map(CompletableFuture::join).toList();

		assertThat(responses).extracting(OrderCreateResponse::getPortonePaymentId).containsOnly(
			responses.get(0).getPortonePaymentId());
		assertThat(countOrders()).isEqualTo(1);
		assertThat(findStock()).isEqualTo(99);
	}

	@Test
	@DisplayName("같은 키로 다른 내용을 주문하면 새 주문을 만들지 않고 예외가 발생한다")
	void sameKeyWithDifferentContent_throws() {
		UUID key = UUID.randomUUID();
		orderFacade.createOrder(customerId, key, request("서울시"));

		assertThatThrownBy(() -> orderFacade.createOrder(customerId, key, request("부산시")))
			.extracting("errorCode").isEqualTo(OrderErrorCode.IDEMPOTENCY_KEY_REUSED);
		assertThat(countOrders()).isEqualTo(1);
		assertThat(findStock()).isEqualTo(99);
	}

	@Test
	@DisplayName("재시도하는 동안 주문이 만료되면 취소된 주문을 성공으로 응답하지 않는다")
	void retryDuringExpiration_throws() {
		UUID key = UUID.randomUUID();
		Long orderId = orderFacade.createOrder(customerId, key, request("서울시")).getOrderId();

		// 만료 처리가 아직 커밋되지 않은 동안에는 재시도가 결과를 기다려야 한다
		CompletableFuture<OrderCreateResponse> retry = transactionTemplate.execute(status -> {
			orderExpirationProcessor.expire(orderId);
			CompletableFuture<OrderCreateResponse> future = CompletableFuture.supplyAsync(
				() -> orderFacade.createOrder(customerId, key, request("서울시")), executor);
			assertThatThrownBy(() -> future.get(500, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
			return future;
		});

		assertThatThrownBy(retry::join).cause()
			.extracting("errorCode").isEqualTo(OrderErrorCode.ORDER_ALREADY_PROCESSED);
		assertThat(countOrders()).isEqualTo(1);
		assertThat(findStock()).isEqualTo(100);
	}

	@Test
	@DisplayName("키가 다르면 같은 상품을 다시 주문할 수 있다")
	void differentKeys_createSeparateOrders() {
		orderFacade.createOrder(customerId, UUID.randomUUID(), request("서울시"));
		orderFacade.createOrder(customerId, UUID.randomUUID(), request("서울시"));

		assertThat(countOrders()).isEqualTo(2);
		assertThat(findStock()).isEqualTo(98);
	}

	private OrderCreateRequest request(String deliveryAddress) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(cartItemId));
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", PAYMENT_AMOUNT);
		ReflectionTestUtils.setField(request, "deliveryAddress", deliveryAddress);
		return request;
	}

	private int countOrders() {
		return jdbcTemplate.queryForObject("select count(*) from orders where customer_id = ?", Integer.class,
			customerId);
	}

	private int findStock() {
		return jdbcTemplate.queryForObject("select stock from products where id = ?", Integer.class, productId);
	}

	private void await(CountDownLatch latch) {
		try {
			latch.await();
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}
}
