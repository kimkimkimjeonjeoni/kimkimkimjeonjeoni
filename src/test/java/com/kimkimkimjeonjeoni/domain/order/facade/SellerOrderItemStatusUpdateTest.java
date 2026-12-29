package com.kimkimkimjeonjeoni.domain.order.facade;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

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
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 이 필요하다. 여러 트랜잭션을 커밋하므로 이 테스트가 만든 데이터는 직접 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class SellerOrderItemStatusUpdateTest {

	private static final long PAYMENT_AMOUNT = 13_000L; // 상품 10,000 + 배송비 3,000
	// 다른 데이터와 섞이지 않도록 실제로 없는 셀러 번호를 쓴다
	private static final Long SELLER_ID = 987_654_399L;

	@Autowired
	private SellerOrderFacade sellerOrderFacade;
	@Autowired
	private OrderFacade orderFacade;
	@Autowired
	private OrderService orderService;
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

	private final ExecutorService executor = Executors.newSingleThreadExecutor();

	private Long customerId;
	private Long brandId;
	private Long productId;
	private Long cartId;
	private Long orderId;
	private Long orderItemId;

	@BeforeEach
	void setUp() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		customerId = customerRepository.save(Customer.create(unique, "password", "회원", unique + "@example.com",
			"010-0000-0000", "서울시")).getId();
		brandId = brandRepository.save(Brand.create("브랜드" + unique, SELLER_ID)).getId();
		Product product = Product.create(SELLER_ID, brandId, 1L, "셀러 주문 테스트", 10_000, "설명", 100, null);
		product.approve();
		productId = productRepository.save(product).getId();
		cartId = cartRepository.save(Cart.create(customerId)).getId();
		Long cartItemId = cartItemRepository.save(CartItem.create(cartId, productId, 1)).getId();

		orderId = orderFacade.createOrder(customerId, UUID.randomUUID(), orderRequest(cartItemId)).getOrderId();
		orderItemId = orderService.findOrderItemList(orderId).get(0).getId();
		jdbcTemplate.update("update orders set status = 'PAID' where id = ?", orderId);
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
	@DisplayName("셀러가 변경한 배송 상태가 단계마다 DB에 저장된다")
	void updateOrderItemStatus_isPersisted() {
		for (OrderItemStatus status : List.of(OrderItemStatus.PREPARING, OrderItemStatus.DELIVERING,
			OrderItemStatus.DELIVERED)) {
			update(status);
			assertThat(findItemStatus()).isEqualTo(status.name());
		}
		assertThat(jdbcTemplate.queryForObject("select delivered_at is not null from order_items where id = ?",
			Boolean.class, orderItemId)).isTrue();
	}

	@Test
	@DisplayName("락을 기다리는 동안 구매 확정된 상품을 배송 완료로 되돌리지 않는다")
	void itemConfirmedWhileWaiting_throws() {
		setItemStatus(OrderItemStatus.DELIVERING);

		// 다른 트랜잭션이 주문을 잠근 동안 셀러 요청을 보내고, 요청이 기다리는 사이 구매 확정을 커밋한다
		CompletableFuture<SellerOrderItemStatusUpdateResponse> waiting = transactionTemplate.execute(tx -> {
			orderService.findOrderForUpdate(orderId);
			CompletableFuture<SellerOrderItemStatusUpdateResponse> future = CompletableFuture.supplyAsync(
				() -> update(OrderItemStatus.DELIVERED), executor);
			awaitOrderLockWaiting();
			setItemStatus(OrderItemStatus.CONFIRMED);
			return future;
		});

		assertThatThrownBy(waiting::join).cause()
			.extracting("errorCode").isEqualTo(OrderErrorCode.INVALID_ORDER_ITEM_STATUS);
		assertThat(findItemStatus()).isEqualTo(OrderItemStatus.CONFIRMED.name());
	}

	private void awaitOrderLockWaiting() {
		await().atMost(Duration.ofSeconds(5)).until(() -> jdbcTemplate.queryForObject("""
			select count(*) from information_schema.processlist
			where id <> connection_id() and db = database() and command <> 'Sleep' and time >= 1
				and info like '%from orders %for update%'
			""", Integer.class) == 1);
	}

	private SellerOrderItemStatusUpdateResponse update(OrderItemStatus status) {
		SellerOrderItemStatusUpdateRequest request = new SellerOrderItemStatusUpdateRequest();
		ReflectionTestUtils.setField(request, "status", status);
		return sellerOrderFacade.updateOrderItemStatus(SELLER_ID, orderItemId, request);
	}

	private OrderCreateRequest orderRequest(Long cartItemId) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(cartItemId));
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", PAYMENT_AMOUNT);
		ReflectionTestUtils.setField(request, "deliveryAddress", "서울시");
		return request;
	}

	private void setItemStatus(OrderItemStatus status) {
		jdbcTemplate.update("update order_items set status = ? where id = ?", status.name(), orderItemId);
	}

	private String findItemStatus() {
		return jdbcTemplate.queryForObject("select status from order_items where id = ?", String.class, orderItemId);
	}
}
