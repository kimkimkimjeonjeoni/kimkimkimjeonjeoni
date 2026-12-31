package com.kimkimkimjeonjeoni.domain.claim.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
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
import com.kimkimkimjeonjeoni.domain.order.component.scheduler.OrderExpirationProcessor;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSummaryRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemListResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemSummaryResponse;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;
import com.kimkimkimjeonjeoni.domain.order.facade.SellerOrderFacade;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentIssueScheduler;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentIssueUpdateRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentIssueResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.facade.PaymentIssueAdminFacade;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;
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
	private SellerOrderFacade sellerOrderFacade;
	@Autowired
	private OrderExpirationProcessor orderExpirationProcessor;
	@Autowired
	private PaymentIssueScheduler paymentIssueScheduler;
	@Autowired
	private PaymentIssueService paymentIssueService;
	@Autowired
	private PaymentIssueAdminFacade paymentIssueAdminFacade;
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
		jdbcTemplate.update("delete from payment_issues where order_id = ?", order.getOrderId());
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
	@DisplayName("PortOne 응답을 받지 못하면 모두 롤백해 다른 요청을 막고, 스케줄러가 같은 내용으로 다시 취소한다")
	void cancel_unconfirmed_schedulerSendsSameRequest() {
		cancelUnconfirmed(UUID.randomUUID());
		assertState("PAID", "ORDERED", "PAID", 0L, 98);
		assertThat(findIssue()).containsEntry("status", "OPEN").containsEntry("attempts", 1);
		assertThatThrownBy(() -> createClaim(ClaimType.CANCEL, 1))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.REFUND_CHECKING);
		assertThatThrownBy(this::prepareShipping)
			.extracting("errorCode").isEqualTo(PaymentErrorCode.REFUND_CHECKING);

		givenPortOneCancelled(0L);
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		paymentIssueScheduler.retryUnconfirmedRefunds();
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
		assertThat(findIssue()).containsEntry("status", "RESOLVED");

		ArgumentCaptor<String> reason = ArgumentCaptor.forClass(String.class);
		ArgumentCaptor<String> idempotencyKey = ArgumentCaptor.forClass(String.class);
		then(paymentGateway).should(times(2)).cancelPayment(eq(order.getPortonePaymentId()), eq(10_000L),
			eq(PAYMENT_AMOUNT), reason.capture(), idempotencyKey.capture());
		assertThat(reason.getAllValues()).containsOnly(reason.getValue());
		assertThat(idempotencyKey.getAllValues()).containsOnly(idempotencyKey.getValue());
		assertThat(idempotencyKey.getValue()).hasSizeBetween(16, 256); // PortOne 규격
	}

	@Test
	@DisplayName("응답만 받지 못하고 PortOne 에서 이미 취소됐으면 다시 취소하지 않고 그 취소를 기록한다")
	void cancel_unconfirmedButCancelled_recordsWithoutCancelAgain() {
		UUID key = UUID.randomUUID();
		cancelUnconfirmed(key);

		givenPortOneCancelled(10_000L);
		paymentIssueScheduler.retryUnconfirmedRefunds();

		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertThat(createClaim(key, ClaimType.CANCEL, 1).getStatus()).isEqualTo(ClaimStatus.COMPLETED);
		assertThat(sumRefunds()).isEqualTo(10_000L);
		then(paymentGateway).should(times(1)).cancelPayment(any(), anyLong(), anyLong(), any(), any());
	}

	@Test
	@DisplayName("PortOne 이 거절하고 취소된 금액도 없으면 이슈를 닫아 배송과 새 취소를 막지 않는다")
	void cancel_refused_closesIssue() {
		cancelUnconfirmed(UUID.randomUUID());
		givenPortOneCancelled(0L);
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "FAILED"));
		paymentIssueScheduler.retryUnconfirmedRefunds();
		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertState("PAID", "ORDERED", "PAID", 0L, 98);

		// 새 취소도 확인되지 않으면 앞선 요청이 아닌 새 요청으로 다시 시작한다
		UUID newKey = UUID.randomUUID();
		cancelUnconfirmed(newKey);
		assertThat(findIssue()).containsEntry("status", "OPEN").containsEntry("attempts", 1);
		assertThat((String)findIssue().get("request")).contains(newKey.toString());

		paymentIssueService.closeRefused((String)findIssue().get("idempotencyKey"));
		prepareShipping();
	}

	@Test
	@DisplayName("PortOne 이 거절했어도 취소된 금액이 있으면 이슈를 닫지 않는다")
	void cancel_refusedButCancelled_keepsIssueOpen() {
		cancelUnconfirmed(UUID.randomUUID());
		given(paymentGateway.findPayment(any())).willReturn(portOnePayment(0L), portOnePayment(10_000L));
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "FAILED"));

		paymentIssueScheduler.retryUnconfirmedRefunds();
		assertThat(findIssue()).containsEntry("status", "OPEN").containsEntry("attempts", 2);

		paymentIssueScheduler.retryUnconfirmedRefunds();
		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
	}

	@Test
	@DisplayName("관리자는 PortOne 취소 금액이 우리 기록과 같을 때 이슈를 닫을 수 있고, 다르면 확인했다고 해야 닫을 수 있다")
	void closeIssue_checksPortOneAmount() {
		cancelUnconfirmed(UUID.randomUUID());
		Long issueId = findIssueId();
		assertThat(paymentIssueAdminFacade.findPaymentIssueList(PaymentIssueStatus.OPEN,
			PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "id"))).getContent())
			.extracting("id").contains(issueId);

		givenPortOneCancelled(5_000L); // 콘솔에서 다른 금액을 취소함
		assertThatThrownBy(() -> closeIssue(issueId, false))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_ISSUE_UNSETTLED);
		assertThat(findIssue()).containsEntry("status", "OPEN");

		assertThat(closeIssue(issueId, true).getLastError()).isEqualTo("관리자 확인: 콘솔에서 확인함");
		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertThatThrownBy(() -> closeIssue(issueId, true))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_ISSUE_ALREADY_CLOSED);
		prepareShipping();
	}

	@Test
	@DisplayName("PortOne 에서 취소되지 않은 것이 확인되면 관리자가 바로 닫을 수 있다")
	void closeIssue_notCancelled_closes() {
		cancelUnconfirmed(UUID.randomUUID());
		givenPortOneCancelled(0L);

		closeIssue(findIssueId(), false);

		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		prepareShipping();
	}

	@Test
	@DisplayName("자동 재시도를 다 쓴 이슈도 관리자가 다시 시도하면, 이미 된 취소를 기록하고 다시 취소하지 않는다")
	void retryIssue_afterAutoAttemptsExhausted_recordsRefund() {
		cancelUnconfirmed(UUID.randomUUID());
		jdbcTemplate.update("update payment_issues set attempt_count = ? where order_id = ?",
			PaymentIssue.MAX_AUTO_ATTEMPTS, order.getOrderId());
		givenPortOneCancelled(10_000L);
		paymentIssueScheduler.retryUnconfirmedRefunds();
		assertThat(findIssue()).containsEntry("status", "OPEN");

		assertThat(paymentIssueAdminFacade.retryPaymentIssue(findIssueId()).getStatus())
			.isEqualTo(PaymentIssueStatus.RESOLVED);

		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
		assertThat(sumRefunds()).isEqualTo(10_000L);
		then(paymentGateway).should(times(1)).cancelPayment(any(), anyLong(), anyLong(), any(), any());
	}

	@Test
	@DisplayName("다시 시도해도 확인하지 못하면 이슈를 열어 두고, PortOne 이 거절하면 닫는다")
	void retryIssue_unconfirmedThenRefused() {
		cancelUnconfirmed(UUID.randomUUID());
		Long issueId = findIssueId();
		givenPortOneCancelled(0L);
		assertThatThrownBy(() -> paymentIssueAdminFacade.retryPaymentIssue(issueId))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_ISSUE_RETRY_FAILED);
		assertThat(findIssue()).containsEntry("status", "OPEN").containsEntry("attempts", 2);

		givenCancelResult(PaymentGatewayCancelInfo.of(null, "FAILED"));
		assertThatThrownBy(() -> paymentIssueAdminFacade.retryPaymentIssue(issueId))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_ISSUE_REFUSED);
		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertState("PAID", "ORDERED", "PAID", 0L, 98);
	}

	@Test
	@DisplayName("반품 환불을 확인하지 못했으면 거절할 수 없고, 다시 완료하면 한 번만 환불한다")
	void completeReturn_unconfirmed_cannotReject() {
		Long claimId = createInspectingReturn();
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "REQUESTED"));
		assertThatThrownBy(() -> updateStatus(claimId, ClaimStatus.COMPLETED))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);

		assertThatThrownBy(() -> updateStatus(claimId, ClaimStatus.REJECTED))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.REFUND_CHECKING);

		assertThatThrownBy(() -> paymentIssueAdminFacade.retryPaymentIssue(findIssueId()))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_ISSUE_NOT_RETRYABLE);

		givenPortOneCancelled(10_000L);
		assertThat(updateStatus(claimId, ClaimStatus.COMPLETED)).isEqualTo(ClaimStatus.COMPLETED);
		assertThat(findIssue()).containsEntry("status", "RESOLVED");
		assertThat(sumRefunds()).isEqualTo(10_000L);
		then(paymentGateway).should(times(1)).cancelPayment(any(), anyLong(), anyLong(), any(), any());
	}

	@Test
	@DisplayName("PortOne 이 반품 환불을 거절한 것이 확인되면 다시 거절할 수 있다")
	void completeReturn_refused_canReject() {
		Long claimId = createInspectingReturn();
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "REQUESTED"));
		assertThatThrownBy(() -> updateStatus(claimId, ClaimStatus.COMPLETED))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);

		givenPortOneCancelled(0L);
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "FAILED"));
		assertThatThrownBy(() -> updateStatus(claimId, ClaimStatus.COMPLETED))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.REFUND_FAILED);

		assertThat(updateStatus(claimId, ClaimStatus.REJECTED)).isEqualTo(ClaimStatus.REJECTED);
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

	@Test
	@DisplayName("전체 환불로 취소된 주문은 셀러 목록, 상세, 상태별 개수에 나오지만 배송 상태는 바꿀 수 없다")
	void fullyRefundedOrder_isVisibleToSeller() {
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		createClaim(ClaimType.CANCEL, 2);
		assertState("CANCELLED", "CANCELLED", "CANCELLED", PAYMENT_AMOUNT, 100);

		assertThat(findSellerOrderItemIds()).containsExactly(orderItemId);
		assertThat(sellerOrderFacade.findOrderItem(SELLER_ID, orderItemId).getStatus())
			.isEqualTo(OrderItemStatus.CANCELLED);
		assertThat(findSellerSummary().getCancelledCount()).isEqualTo(1);

		SellerOrderItemStatusUpdateRequest request = new SellerOrderItemStatusUpdateRequest();
		ReflectionTestUtils.setField(request, "status", OrderItemStatus.PREPARING);
		assertThatThrownBy(() -> sellerOrderFacade.updateOrderItemStatus(SELLER_ID, orderItemId, request))
			.extracting("errorCode").isEqualTo(OrderErrorCode.ORDER_ITEM_NOT_FOUND);
	}

	@Test
	@DisplayName("결제 전에 만료되어 취소된 주문은 셀러 목록, 상세, 상태별 개수에 나오지 않는다")
	void expiredOrder_isHiddenFromSeller() {
		jdbcTemplate.update("update payments set status = 'READY', paid_at = null where order_id = ?",
			order.getOrderId());
		jdbcTemplate.update("update orders set status = 'PENDING_PAYMENT' where id = ?", order.getOrderId());
		orderExpirationProcessor.expire(order.getOrderId());
		assertState("CANCELLED", "CANCELLED", "FAILED", 0L, 100);

		assertThat(findSellerOrderItemIds()).isEmpty();
		assertThatThrownBy(() -> sellerOrderFacade.findOrderItem(SELLER_ID, orderItemId))
			.extracting("errorCode").isEqualTo(OrderErrorCode.ORDER_ITEM_NOT_FOUND);
		assertThat(findSellerSummary().getCancelledCount()).isZero();
	}

	@Test
	@DisplayName("같은 멱등성 키로 다시 보내면 처음 결과를 돌려주고, 새 키를 쓰면 나머지를 취소한다")
	void cancel_sameKey_returnsFirstClaim() {
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		UUID firstKey = UUID.randomUUID();
		ClaimCreateResponse first = createClaim(firstKey, ClaimType.CANCEL, 1);

		assertThat(createClaim(firstKey, ClaimType.CANCEL, 1)).usingRecursiveComparison().isEqualTo(first);
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
		assertThat(sumRefunds()).isEqualTo(10_000L);

		// 주문 전체가 취소된 뒤의 재전송도 처음 결과를 돌려준다
		UUID secondKey = UUID.randomUUID();
		ClaimCreateResponse second = createClaim(secondKey, ClaimType.CANCEL, 1);
		assertThat(second.getClaimId()).isNotEqualTo(first.getClaimId());
		assertThat(createClaim(secondKey, ClaimType.CANCEL, 1).getClaimId()).isEqualTo(second.getClaimId());
		assertState("CANCELLED", "CANCELLED", "CANCELLED", PAYMENT_AMOUNT, 100);
	}

	@Test
	@DisplayName("같은 멱등성 키를 다른 내용의 요청에 쓰면 거절한다")
	void cancel_sameKeyDifferentRequest_throws() {
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		UUID key = UUID.randomUUID();
		createClaim(key, ClaimType.CANCEL, 1);

		assertThatThrownBy(() -> createClaim(key, ClaimType.RETURN, 1))
			.extracting("errorCode").isEqualTo(ClaimErrorCode.IDEMPOTENCY_KEY_REUSED);
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
	}

	@Test
	@DisplayName("같은 요청이 동시에 와도 한 번만 환불하고 모두 같은 클레임을 돌려준다")
	void cancel_concurrentSameKey_refundsOnce() {
		givenCancelResult(PaymentGatewayCancelInfo.of("cancel-id", "SUCCEEDED"));
		UUID key = UUID.randomUUID();

		List<CompletableFuture<ClaimCreateResponse>> requests = IntStream.range(0, 5)
			.mapToObj(i -> CompletableFuture.supplyAsync(() -> createClaim(key, ClaimType.CANCEL, 1)))
			.toList();

		assertThat(requests.stream().map(request -> request.join().getClaimId()).distinct()).hasSize(1);
		assertState("PAID", "ORDERED", "PARTIALLY_CANCELLED", 10_000L, 99);
		then(paymentGateway).should(times(1)).cancelPayment(any(), anyLong(), anyLong(), any(), any());
	}

	private List<Long> findSellerOrderItemIds() {
		return sellerOrderFacade.findOrderItemList(SELLER_ID,
			new SellerOrderItemSearchRequest(null, null, null, null, null, null, null)).getContent().stream()
			.map(SellerOrderItemListResponse::getOrderItemId)
			.toList();
	}

	private SellerOrderItemSummaryResponse findSellerSummary() {
		return sellerOrderFacade.findOrderItemSummary(SELLER_ID, new SellerOrderItemSummaryRequest(null, null));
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

	private PaymentGatewayInfo portOnePayment(long cancelledAmount) {
		return PaymentGatewayInfo.of(order.getPortonePaymentId(), cancelledAmount > 0 ? "PARTIAL_CANCELLED" : "PAID",
			PAYMENT_AMOUNT, cancelledAmount, "KRW", "CARD", LocalDateTime.now(), cancelledAmount > 0
				? List.of(PaymentGatewayInfo.Cancellation.of("portone-cancel-id", "SUCCEEDED", cancelledAmount))
				: List.of());
	}

	private void givenPortOneCancelled(long cancelledAmount) {
		given(paymentGateway.findPayment(any())).willReturn(portOnePayment(cancelledAmount));
	}

	private void cancelUnconfirmed(UUID idempotencyKey) {
		givenCancelResult(PaymentGatewayCancelInfo.of(null, "REQUESTED"));
		assertThatThrownBy(() -> createClaim(idempotencyKey, ClaimType.CANCEL, 1))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);
	}

	private Long createInspectingReturn() {
		jdbcTemplate.update("update order_items set status = 'DELIVERED', delivered_at = ? where id = ?",
			LocalDateTime.now(), orderItemId);
		Long claimId = createClaim(ClaimType.RETURN, 1).getClaimId();
		updateStatus(claimId, ClaimStatus.APPROVED);
		updateStatus(claimId, ClaimStatus.PICKING_UP);
		updateStatus(claimId, ClaimStatus.INSPECTING);
		return claimId;
	}

	private void prepareShipping() {
		SellerOrderItemStatusUpdateRequest request = new SellerOrderItemStatusUpdateRequest();
		ReflectionTestUtils.setField(request, "status", OrderItemStatus.PREPARING);
		sellerOrderFacade.updateOrderItemStatus(SELLER_ID, orderItemId, request);
	}

	private Long findIssueId() {
		return jdbcTemplate.queryForObject("select id from payment_issues where order_id = ?", Long.class,
			order.getOrderId());
	}

	private PaymentIssueResponse closeIssue(Long issueId, boolean force) {
		PaymentIssueUpdateRequest request = new PaymentIssueUpdateRequest();
		ReflectionTestUtils.setField(request, "memo", "콘솔에서 확인함");
		ReflectionTestUtils.setField(request, "force", force);
		return paymentIssueAdminFacade.updatePaymentIssue(issueId, request);
	}

	// 가장 최근 이슈 (클레임마다 따로 생긴다)
	private Map<String, Object> findIssue() {
		return jdbcTemplate.queryForMap("""
			select status, attempt_count as attempts, claim_request as request, idempotency_key as idempotencyKey
			from payment_issues where order_id = ? order by id desc limit 1""", order.getOrderId());
	}

	private ClaimCreateResponse createClaim(ClaimType claimType, int quantity) {
		return createClaim(UUID.randomUUID(), claimType, quantity);
	}

	private ClaimCreateResponse createClaim(UUID idempotencyKey, ClaimType claimType, int quantity) {
		ClaimItemRequest item = new ClaimItemRequest();
		ReflectionTestUtils.setField(item, "orderItemId", orderItemId);
		ReflectionTestUtils.setField(item, "quantity", quantity);
		ClaimCreateRequest request = new ClaimCreateRequest();
		ReflectionTestUtils.setField(request, "orderId", order.getOrderId());
		ReflectionTestUtils.setField(request, "claimType", claimType);
		ReflectionTestUtils.setField(request, "claimReasonType", ClaimReasonType.DEFECT);
		ReflectionTestUtils.setField(request, "items", List.of(item));
		return claimService.createClaim(customerId, idempotencyKey, request);
	}

	private ClaimStatus updateStatus(Long claimId, ClaimStatus status) {
		SellerClaimStatusUpdateRequest request = new SellerClaimStatusUpdateRequest();
		ReflectionTestUtils.setField(request, "status", status);
		ReflectionTestUtils.setField(request, "rejectReason", status == ClaimStatus.REJECTED ? "거절 사유" : null);
		return sellerClaimService.updateClaimStatus(SELLER_ID, claimId, request).getStatus();
	}

	private OrderCreateRequest orderRequest(Long cartItemId) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(cartItemId));
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", PAYMENT_AMOUNT);
		ReflectionTestUtils.setField(request, "deliveryAddress", "서울시");
		return request;
	}
}
