package com.kimkimkimjeonjeoni.domain.payment.facade;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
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
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentConfirmRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

/**
 * 결제 승인 테스트 (PortOne 은 가짜로 대체)
 */
// 실제 MySQL 이 필요하다. 여러 트랜잭션을 커밋하므로 이 테스트가 만든 데이터는 직접 지운다
@SpringBootTest
class PaymentConfirmTest {

	private static final long PAYMENT_AMOUNT = 13_000L; // 상품 10,000 + 배송비 3,000
	// 다른 데이터와 섞이지 않도록 실제로 없는 번호를 쓴다
	private static final Long SELLER_ID = 987_654_176L;
	private static final Long OTHER_PRODUCT_ID = 987_654_176L;

	@Autowired
	private PaymentFacade paymentFacade;
	@Autowired
	private PaymentIssueAdminFacade paymentIssueAdminFacade;
	@Autowired
	private OrderFacade orderFacade;
	@Autowired
	private OrderExpirationProcessor orderExpirationProcessor;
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
	@MockitoBean
	private PaymentGateway paymentGateway;

	private Long customerId;
	private Long brandId;
	private Long productId;
	private Long cartId;
	private Long otherCartItemId;
	private OrderCreateResponse order;

	@BeforeEach
	void setUp() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		customerId = customerRepository.save(Customer.create(unique, "password", "회원", unique + "@example.com",
			"010-0000-0000", "서울시")).getId();
		brandId = brandRepository.save(Brand.create("브랜드" + unique, SELLER_ID)).getId();
		Product product = Product.create(SELLER_ID, brandId, 1L, "결제 테스트", 10_000, "설명", 100, null);
		product.approve();
		productId = productRepository.save(product).getId();
		cartId = cartRepository.save(Cart.create(customerId)).getId();
		Long cartItemId = cartItemRepository.save(CartItem.create(cartId, productId, 1)).getId();
		otherCartItemId = cartItemRepository.save(CartItem.create(cartId, OTHER_PRODUCT_ID, 1)).getId();
		order = orderFacade.createOrder(customerId, UUID.randomUUID(), orderRequest(cartItemId));
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("delete from payment_issues where portone_payment_id = ?", order.getPortonePaymentId());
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
	@DisplayName("결제를 승인하면 주문이 결제 완료되고 주문한 상품만 장바구니에서 빠지며, 다시 요청해도 성공한다")
	void confirmPayment_success() {
		givenPortOnePaid(PAYMENT_AMOUNT, "KRW");

		confirm();
		confirm();

		assertThat(findPaymentStatus()).isEqualTo("PAID");
		assertThat(findOrderStatus()).isEqualTo("PAID");
		assertThat(jdbcTemplate.queryForList("select id from cart_items where cart_id = ?", Long.class, cartId))
			.containsExactly(otherCartItemId);
		then(paymentGateway).should(never()).cancelPayment(any(), anyLong(), anyLong(), any(), any());
	}

	@ParameterizedTest
	@CsvSource({"1000, KRW", "13000, USD"})
	@DisplayName("결제 금액이나 통화가 주문과 다르면 승인하지 않고 결제된 금액을 취소한다")
	void confirmPayment_amountOrCurrencyMismatch_cancels(long amount, String currency) {
		givenPortOnePaid(amount, currency);
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));

		assertThatThrownBy(this::confirm)
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_AMOUNT_MISMATCH);

		assertThat(findPaymentStatus()).isEqualTo("FAILED");
		assertThat(findOrderStatus()).isEqualTo("PENDING_PAYMENT");
		then(paymentGateway).should().cancelPayment(eq(order.getPortonePaymentId()), eq(amount), eq(amount), any(),
			any());
	}

	@Test
	@DisplayName("만료된 주문이 결제됐으면 승인하지 않고 전액 취소한다")
	void confirmPayment_expiredOrder_cancels() {
		givenPortOnePaid(PAYMENT_AMOUNT, "KRW");
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		orderExpirationProcessor.expire(order.getOrderId());

		assertThatThrownBy(this::confirm).extracting("errorCode").isEqualTo(PaymentErrorCode.ORDER_EXPIRED);

		assertThat(findOrderStatus()).isEqualTo("CANCELLED");
		then(paymentGateway).should().cancelPayment(eq(order.getPortonePaymentId()), eq(PAYMENT_AMOUNT),
			eq(PAYMENT_AMOUNT), any(), any());
	}

	@Test
	@DisplayName("PortOne 자동 취소에 실패하면 취소됐다고 안내하지 않고, 주문이 만료된 뒤 재시도해도 같은 내용으로 취소를 요청한다")
	void confirmPayment_cancelFailed_retriesWithSameRequest() {
		givenPortOnePaid(1_000L, "KRW");
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "FAILED"));

		assertThatThrownBy(this::confirm)
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CANCEL_FAILED);
		assertThatThrownBy(this::confirm)
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CANCEL_FAILED);

		assertThat(findIssue()).containsEntry("type", "AUTO_CANCEL_FAILED").containsEntry("status", "OPEN")
			.containsEntry("amount", 1_000L).containsEntry("attempts", 2);

		orderExpirationProcessor.expire(order.getOrderId());
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		assertThatThrownBy(this::confirm)
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_AMOUNT_MISMATCH);
		assertThat(findIssue()).containsEntry("status", "RESOLVED");

		ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<String> idempotencyKey = ArgumentCaptor.forClass(String.class);
		then(paymentGateway).should(times(3)).cancelPayment(any(), eq(1_000L), eq(1_000L), reason.capture(),
			idempotencyKey.capture());
		assertThat(reason.getAllValues()).containsOnly(reason.getValue());
		assertThat(idempotencyKey.getAllValues()).containsOnly(idempotencyKey.getValue());
	}

	@ParameterizedTest
	@CsvSource({"PAID, 0, 2", "CANCELLED, 13000, 1"})
	@DisplayName("관리자가 자동 취소를 다시 시도하면 남은 결제를 취소하고, 이미 취소됐으면 이슈만 닫는다")
	void retryAutoCancelIssue(String portOneStatus, long cancelledAmount, int cancelCount) {
		orderExpirationProcessor.expire(order.getOrderId());
		givenPortOnePaid(PAYMENT_AMOUNT, "KRW");
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "FAILED"));
		assertThatThrownBy(this::confirm)
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CANCEL_FAILED);
		Long issueId = jdbcTemplate.queryForObject("select id from payment_issues where portone_payment_id = ?",
			Long.class, order.getPortonePaymentId());

		given(paymentGateway.findPayment(order.getPortonePaymentId())).willReturn(PaymentGatewayInfo.of(
			order.getPortonePaymentId(), portOneStatus, PAYMENT_AMOUNT, cancelledAmount, "KRW", "CARD",
			LocalDateTime.now()));
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		paymentIssueAdminFacade.retryPaymentIssue(issueId);

		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertThat(findOrderStatus()).isEqualTo("CANCELLED");
		then(paymentGateway).should(times(cancelCount)).cancelPayment(any(), eq(PAYMENT_AMOUNT), eq(PAYMENT_AMOUNT),
			any(), any());
	}

	@ParameterizedTest
	@CsvSource({"SUCCEEDED, PAYMENT_PARTIALLY_CANCELLED", "FAILED, PAYMENT_CHECK_REQUIRED"})
	@DisplayName("승인 전에 일부 취소된 결제는 남은 금액만 취소하고, 취소를 확인하지 못하면 확인 필요로 응답한다")
	void confirmPayment_partiallyCancelled_cancelsRemaining(String cancelStatus, PaymentErrorCode expected) {
		given(paymentGateway.findPayment(order.getPortonePaymentId())).willReturn(PaymentGatewayInfo.of(
			order.getPortonePaymentId(), "PARTIAL_CANCELLED", PAYMENT_AMOUNT, 3_000L, "KRW", "CARD",
			LocalDateTime.now()));
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", cancelStatus));

		assertThatThrownBy(this::confirm).extracting("errorCode").isEqualTo(expected);

		then(paymentGateway).should().cancelPayment(eq(order.getPortonePaymentId()), eq(10_000L), eq(10_000L),
			any(), any());
	}

	private void givenPortOnePaid(long amount, String currency) {
		given(paymentGateway.findPayment(order.getPortonePaymentId())).willReturn(PaymentGatewayInfo.of(
			order.getPortonePaymentId(), "PAID", amount, 0, currency, "CARD", LocalDateTime.now()));
	}

	private void givenCancelResult(PaymentGatewayCancelInfo cancelInfo) {
		given(paymentGateway.cancelPayment(any(), anyLong(), anyLong(), any(), any())).willReturn(cancelInfo);
	}

	private PaymentConfirmResponse confirm() {
		PaymentConfirmRequest request = new PaymentConfirmRequest();
		ReflectionTestUtils.setField(request, "orderId", order.getOrderId());
		ReflectionTestUtils.setField(request, "portonePaymentId", order.getPortonePaymentId());
		return paymentFacade.confirmPayment(customerId, request);
	}

	private OrderCreateRequest orderRequest(Long cartItemId) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(cartItemId));
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", PAYMENT_AMOUNT);
		ReflectionTestUtils.setField(request, "deliveryAddress", "서울시");
		return request;
	}

	private Map<String, Object> findIssue() {
		return jdbcTemplate.queryForMap("""
			select type, status, amount, attempt_count as attempts from payment_issues
			where portone_payment_id = ?""", order.getPortonePaymentId());
	}

	private String findPaymentStatus() {
		return jdbcTemplate.queryForObject("select status from payments where order_id = ?", String.class,
			order.getOrderId());
	}

	private String findOrderStatus() {
		return jdbcTemplate.queryForObject("select status from orders where id = ?", String.class,
			order.getOrderId());
	}
}
