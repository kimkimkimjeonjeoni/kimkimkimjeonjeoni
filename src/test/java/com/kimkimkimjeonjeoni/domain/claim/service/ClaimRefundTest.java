package com.kimkimkimjeonjeoni.domain.claim.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimItemRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

/**
 * 클레임 환불 테스트 (PortOne 은 가짜로 대체)
 */
// 실제 MySQL 이 필요하다. 여러 트랜잭션을 커밋하므로 이 테스트가 만든 데이터는 직접 지운다
@SpringBootTest
class ClaimRefundTest {

	private static final long PAYMENT_AMOUNT = 23_000L; // 상품 10,000 x 2 + 배송비 3,000
	// 다른 데이터와 섞이지 않도록 실제로 없는 번호를 쓴다
	private static final Long SELLER_ID = 987_654_209L;

	@Autowired
	private ClaimService claimService;
	@Autowired
	private SellerClaimService sellerClaimService;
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
	@MockitoBean
	private PaymentGateway paymentGateway;

	private Long customerId;
	private Long brandId;
	private Long productId;
	private Long cartId;
	private Long orderItemId;
	private OrderCreateResponse order;

	// 상품 2개를 주문하고 결제까지 끝난 상태
	@BeforeEach
	void setUp() {
		String unique = UUID.randomUUID().toString().substring(0, 12);
		customerId = customerRepository.save(Customer.create(unique, "password", "회원", unique + "@example.com",
			"010-0000-0000", "서울시")).getId();
		brandId = brandRepository.save(Brand.create("브랜드" + unique, SELLER_ID)).getId();
		Product product = Product.create(SELLER_ID, brandId, 1L, "환불 테스트", 10_000, "설명", 100, null);
		product.approve();
		productId = productRepository.save(product).getId();
		cartId = cartRepository.save(Cart.create(customerId)).getId();
		Long cartItemId = cartItemRepository.save(CartItem.create(cartId, productId, 2)).getId();
		order = orderFacade.createOrder(customerId, UUID.randomUUID(), orderRequest(cartItemId));
		orderItemId = jdbcTemplate.queryForObject("select id from order_items where order_id = ?", Long.class,
			order.getOrderId());
		jdbcTemplate.update("update orders set status = 'PAID' where id = ?", order.getOrderId());
		jdbcTemplate.update("update payments set status = 'PAID', paid_at = ? where order_id = ?",
			LocalDateTime.now(), order.getOrderId());
	}

	@AfterEach
	void tearDown() {
		jdbcTemplate.update("delete from refunds where claim_id in (select id from claims where customer_id = ?)",
			customerId);
		jdbcTemplate.update("delete from claim_items where claim_id in (select id from claims where customer_id = ?)",
			customerId);
		jdbcTemplate.update("delete from claims where customer_id = ?", customerId);
		jdbcTemplate.update("delete from payments where order_id = ?", order.getOrderId());
		jdbcTemplate.update("delete from order_items where order_id = ?", order.getOrderId());
		jdbcTemplate.update("delete from orders where customer_id = ?", customerId);
		jdbcTemplate.update("delete from cart_items where cart_id = ?", cartId);
		jdbcTemplate.update("delete from carts where id = ?", cartId);
		jdbcTemplate.update("delete from products where id = ?", productId);
		jdbcTemplate.update("delete from brands where id = ?", brandId);
		jdbcTemplate.update("delete from customers where id = ?", customerId);
	}

	@Test
	@DisplayName("일부를 취소하면 그만큼 환불하고, 나머지까지 취소하면 배송비도 환불하고 주문이 취소된다")
	void cancel_partialThenRest() {
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));

		assertThat(createClaim(ClaimType.CANCEL, 1).getStatus()).isEqualTo(ClaimStatus.COMPLETED);
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);

		createClaim(ClaimType.CANCEL, 1);
		assertState("CANCELLED", "CANCELLED", "CANCELLED", PAYMENT_AMOUNT, 100);
		assertThat(sumRefunds()).isEqualTo(PAYMENT_AMOUNT);
	}

	@Test
	@DisplayName("PortOne 응답을 받지 못하면 모두 롤백하고, 다시 취소하면 같은 내용으로 요청한다")
	void cancel_retryAfterFailure_sendsSameRequest() {
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "REQUESTED"));
		assertThatThrownBy(() -> createClaim(ClaimType.CANCEL, 1))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);
		assertState("PAID", "ORDERED", "PAID", 0L, 98);

		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		createClaim(ClaimType.CANCEL, 1);
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);

		ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<String> idempotencyKey = ArgumentCaptor.forClass(String.class);
		then(paymentGateway).should(times(2)).cancelPayment(eq(order.getPortonePaymentId()), eq(10_000L),
			eq(PAYMENT_AMOUNT), reason.capture(), idempotencyKey.capture());
		assertThat(reason.getAllValues()).containsOnly(reason.getValue());
		assertThat(idempotencyKey.getAllValues()).containsOnly(idempotencyKey.getValue());
		assertThat(idempotencyKey.getValue()).hasSizeBetween(16, 256); // PortOne 규격
	}

	@Test
	@DisplayName("반품은 검수 단계에서만 완료할 수 있고, 그 전에는 환불을 요청하지 않는다")
	void completeReturn_onlyAfterInspection() {
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		jdbcTemplate.update("update order_items set status = 'DELIVERED', delivered_at = ? where id = ?",
			LocalDateTime.now(), orderItemId);
		Long claimId = createClaim(ClaimType.RETURN, 2).getClaimId();

		assertThatThrownBy(() -> updateStatus(claimId, ClaimStatus.COMPLETED))
			.extracting("errorCode").isEqualTo(ClaimErrorCode.INVALID_CLAIM_STATUS);
		then(paymentGateway).should(never()).cancelPayment(any(), anyLong(), anyLong(), any(), any());

		updateStatus(claimId, ClaimStatus.APPROVED);
		updateStatus(claimId, ClaimStatus.PICKING_UP);
		updateStatus(claimId, ClaimStatus.INSPECTING);
		updateStatus(claimId, ClaimStatus.COMPLETED);
		assertState("CANCELLED", "RETURNED", "PARTIALLY_CANCELLED", 20_000L, 100); // 배송비는 환불하지 않음
	}

	private void assertState(String orderStatus, String itemStatus, String paymentStatus, long cancelledAmount,
		int stock) {
		assertThat(jdbcTemplate.queryForMap("""
			select o.status as orderStatus, i.status as itemStatus, p.status as paymentStatus,
				p.cancelled_amount as cancelledAmount, pr.stock as stock
			from orders o
			join order_items i on i.order_id = o.id
			join payments p on p.order_id = o.id
			join products pr on pr.id = i.product_id
			where o.id = ?""", order.getOrderId()))
			.containsEntry("orderStatus", orderStatus)
			.containsEntry("itemStatus", itemStatus)
			.containsEntry("paymentStatus", paymentStatus)
			.containsEntry("cancelledAmount", cancelledAmount)
			.containsEntry("stock", stock);
	}

	private Long sumRefunds() {
		return jdbcTemplate.queryForObject(
			"select sum(r.amount) from refunds r join claims c on c.id = r.claim_id where c.customer_id = ?",
			Long.class, customerId);
	}

	private void givenCancelResult(PaymentGatewayCancelInfo cancelInfo) {
		given(paymentGateway.cancelPayment(any(), anyLong(), anyLong(), any(), any())).willReturn(cancelInfo);
	}

	private ClaimCreateResponse createClaim(ClaimType claimType, int quantity) {
		ClaimItemRequest item = new ClaimItemRequest();
		ReflectionTestUtils.setField(item, "orderItemId", orderItemId);
		ReflectionTestUtils.setField(item, "quantity", quantity);
		ClaimCreateRequest request = new ClaimCreateRequest();
		ReflectionTestUtils.setField(request, "orderId", order.getOrderId());
		ReflectionTestUtils.setField(request, "claimType", claimType);
		ReflectionTestUtils.setField(request, "claimReasonType", ClaimReasonType.DEFECT);
		ReflectionTestUtils.setField(request, "items", List.of(item));
		return claimService.createClaim(customerId, request);
	}

	private void updateStatus(Long claimId, ClaimStatus status) {
		SellerClaimStatusUpdateRequest request = new SellerClaimStatusUpdateRequest();
		ReflectionTestUtils.setField(request, "status", status);
		sellerClaimService.updateClaimStatus(SELLER_ID, claimId, request);
	}

	private OrderCreateRequest orderRequest(Long cartItemId) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(cartItemId));
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", PAYMENT_AMOUNT);
		ReflectionTestUtils.setField(request, "deliveryAddress", "서울시");
		return request;
	}
}
