package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import static org.assertj.core.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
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

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

// 실제 MySQL 이 필요하다. 여러 트랜잭션을 커밋하므로 이 테스트가 만든 데이터는 직접 지운다
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
class OrderExpirationProcessorTest {

	private static final long PAYMENT_AMOUNT = 12_000L; // 상품 10,000 - 쿠폰 1,000 + 배송비 3,000
	private static final int STOCK = 10;
	// 다른 데이터와 섞이지 않도록 실제로 없는 셀러 번호를 쓴다
	private static final Long SELLER_ID = 987_654_321L;

	@Autowired
	private OrderExpirationProcessor orderExpirationProcessor;
	@Autowired
	private OrderService orderService;
	@Autowired
	private CouponRepository couponRepository;
	@Autowired
	private CustomerCouponRepository customerCouponRepository;
	@Autowired
	private TransactionTemplate transactionTemplate;
	@Autowired
	private OrderFacade orderFacade;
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

	private Long customerId;
	private Long brandId;
	private Long productId;
	private Long cartId;
	private Long cartItemId;
	private Long couponId;
	private Long customerCouponId;
	private Long orderId;
	private final UUID idempotencyKey = UUID.randomUUID();

	@BeforeEach
	void setUp() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		LocalDateTime now = LocalDateTime.now();
		customerId = customerRepository.save(Customer.create(unique, "password", "회원", unique + "@example.com",
			"010-0000-0000", "서울시")).getId();
		brandId = brandRepository.save(Brand.create("브랜드" + unique, SELLER_ID)).getId();
		Product product = Product.create(SELLER_ID, brandId, 1L, "만료 테스트", 10_000, "설명", STOCK, null);
		product.approve();
		productId = productRepository.save(product).getId();
		cartId = cartRepository.save(Cart.create(customerId)).getId();
		cartItemId = cartItemRepository.save(CartItem.create(cartId, productId, 1)).getId();
		Coupon coupon = couponRepository.save(Coupon.create(CouponIssueType.PLATFORM, null, 1L, "만료 테스트 쿠폰",
			CouponDiscountType.AMOUNT, BigDecimal.valueOf(1_000), null, BigDecimal.ZERO, 100, now.minusDays(1),
			now.plusDays(1), now.minusDays(1), now.plusDays(1), true));
		couponId = coupon.getId();
		customerCouponId = customerCouponRepository.save(CustomerCoupon.create(customerId, coupon, now)).getId();

		orderId = orderFacade.createOrder(customerId, idempotencyKey, request()).getOrderId();
		assertThat(findStock()).isEqualTo(STOCK - 1);
		assertThat(findStatus("customer_coupons", "id", customerCouponId)).isEqualTo("USED");
	}

	@AfterEach
	void tearDown() {
		String orderIds = "(select id from orders where customer_id = ?)";
		jdbcTemplate.update("delete from payments where order_id in " + orderIds, customerId);
		jdbcTemplate.update("delete from order_items where order_id in " + orderIds, customerId);
		jdbcTemplate.update("delete from orders where customer_id = ?", customerId);
		jdbcTemplate.update("delete from customer_coupons where customer_id = ?", customerId);
		jdbcTemplate.update("delete from coupons where id = ?", couponId);
		jdbcTemplate.update("delete from cart_items where cart_id = ?", cartId);
		jdbcTemplate.update("delete from carts where id = ?", cartId);
		jdbcTemplate.update("delete from products where id = ?", productId);
		jdbcTemplate.update("delete from brands where id = ?", brandId);
		jdbcTemplate.update("delete from customers where id = ?", customerId);
	}

	@Test
	@DisplayName("결제가 끝났으면 주문 상태가 아직 바뀌지 않았어도 만료하지 않는다")
	void expire_paidPayment_isSkipped() {
		jdbcTemplate.update("update payments set status = 'PAID' where order_id = ?", orderId);

		orderExpirationProcessor.expire(orderId);

		assertThat(findStatus("orders", "id", orderId)).isEqualTo("PENDING_PAYMENT");
		assertThat(findStatus("order_items", "order_id", orderId)).isEqualTo("ORDERED");
		assertThat(findStatus("payments", "order_id", orderId)).isEqualTo("PAID");
		assertThat(findStatus("customer_coupons", "id", customerCouponId)).isEqualTo("USED");
		assertThat(findStock()).isEqualTo(STOCK - 1);
	}

	@Test
	@DisplayName("같은 주문을 동시에, 그리고 다시 만료해도 재고는 한 번만 복구한다")
	void expire_repeatedly_restoresOnce() {
		List<CompletableFuture<Void>> futures = IntStream.range(0, 4)
			.mapToObj(i -> CompletableFuture.runAsync(() -> orderExpirationProcessor.expire(orderId)))
			.toList();
		futures.forEach(CompletableFuture::join);
		orderExpirationProcessor.expire(orderId);

		assertExpiredOnce();
	}

	@Test
	@DisplayName("결제 시간이 지난 주문만 만료 대상으로 조회한다")
	void findExpiredOrderIdList_returnsOnlyOverdueOrders() {
		LocalDateTime deadline = LocalDateTime.now().minusMinutes(30);
		assertThat(orderService.findExpiredOrderIdList(deadline, 100)).doesNotContain(orderId);

		// 실행 중인 스케줄러가 먼저 처리하지 않도록 커밋하지 않고 확인한다
		transactionTemplate.executeWithoutResult(status -> {
			jdbcTemplate.update("update orders set created_at = '2000-01-01' where id = ?", orderId);
			assertThat(orderService.findExpiredOrderIdList(deadline, 100)).contains(orderId);
			status.setRollbackOnly();
		});
	}

	private void assertExpiredOnce() {
		assertThat(findStatus("orders", "id", orderId)).isEqualTo("CANCELLED");
		assertThat(findStatus("order_items", "order_id", orderId)).isEqualTo("CANCELLED");
		assertThat(findStatus("payments", "order_id", orderId)).isEqualTo("FAILED");
		assertThat(findStatus("customer_coupons", "id", customerCouponId)).isEqualTo("UNUSED");
		assertThat(findStock()).isEqualTo(STOCK);
	}

	private OrderCreateRequest request() {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(cartItemId));
		ReflectionTestUtils.setField(request, "platformCouponId", customerCouponId);
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", PAYMENT_AMOUNT);
		return request;
	}

	private String findStatus(String table, String column, Long id) {
		return jdbcTemplate.queryForObject("select status from " + table + " where " + column + " = ?", String.class,
			id);
	}

	private int findStock() {
		return jdbcTemplate.queryForObject("select stock from products where id = ?", Integer.class, productId);
	}
}
