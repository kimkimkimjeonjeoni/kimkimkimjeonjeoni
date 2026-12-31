package com.kimkimkimjeonjeoni.domain.claim.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.component.ClaimRefundProcessor;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimEstimateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimItemRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimEstimateResponse;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import tools.jackson.databind.json.JsonMapper;

/**
 * 클레임 생성 테스트
 */
@ExtendWith(MockitoExtension.class)
class ClaimServiceTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long ORDER_ID = 100L;
	private static final Long ITEM_ID = 10L;
	private static final Long OTHER_BRAND_ITEM_ID = 11L;
	private static final Long BRAND_ID = 5L;
	private static final long PRICE = 10_000L;
	private static final long DELIVERY_FEE = 3_000L;
	private static final Long CLAIM_ID = 50L;

	@Mock
	private OrderRepository orderRepository;
	@Mock
	private OrderItemRepository orderItemRepository;
	@Mock
	private ClaimRepository claimRepository;
	@Mock
	private ClaimItemRepository claimItemRepository;
	@Mock
	private ClaimRefundProcessor claimRefundProcessor;
	@Mock
	private PaymentIssueService paymentIssueService;
	@Captor
	private ArgumentCaptor<Claim> claimCaptor;
	@Captor
	private ArgumentCaptor<List<ClaimItem>> claimItemsCaptor;

	private Order order;
	private OrderItem orderItem;
	private OrderItem otherBrandItem;
	private ClaimService claimService;

	@BeforeEach
	void setUp() {
		claimService = new ClaimService(JsonMapper.builder().build(),
			new OrderService(orderRepository, orderItemRepository), paymentIssueService, claimRepository,
			orderItemRepository, claimItemRepository, claimRefundProcessor);

		order = BeanUtils.instantiateClass(Order.class);
		ReflectionTestUtils.setField(order, "id", ORDER_ID);
		ReflectionTestUtils.setField(order, "status", OrderStatus.PAID);
		ReflectionTestUtils.setField(order, "deliveryFee", DELIVERY_FEE);
		orderItem = orderItem(ITEM_ID, BRAND_ID);
		otherBrandItem = orderItem(OTHER_BRAND_ITEM_ID, 6L);

		// 두 상품 모두 배송 준비 전, 수량 2개
		lenient().when(orderRepository.findByIdAndCustomerIdForUpdate(ORDER_ID, CUSTOMER_ID))
			.thenReturn(Optional.of(order));
		lenient().when(orderItemRepository.findAllByOrderIdOrderByIdAsc(ORDER_ID))
			.thenReturn(List.of(orderItem, otherBrandItem));
	}

	@Test
	@DisplayName("클레임과 클레임 상품을 저장한다")
	void createClaim_success_savesClaimAndItems() {
		givenClaimSaved();

		ClaimCreateResponse response = claimService.createClaim(CUSTOMER_ID, UUID.randomUUID(),
			request(ClaimType.CANCEL, item(ITEM_ID, 2)));

		assertThat(response.getClaimId()).isEqualTo(CLAIM_ID);
		assertThat(response.getStatus()).isEqualTo(ClaimStatus.REQUESTED);
		assertThat(response.getRefundAmount()).isEqualTo(PRICE * 2); // 다른 상품이 남아 있으면 배송비는 환불하지 않음
		verify(claimItemRepository).saveAll(claimItemsCaptor.capture());
		assertThat(claimItemsCaptor.getValue())
			.extracting(ClaimItem::getClaimId, ClaimItem::getOrderItemId, ClaimItem::getQuantity,
				ClaimItem::getRefundAmount)
			.containsExactly(tuple(CLAIM_ID, ITEM_ID, 2, PRICE * 2));
	}

	@Test
	@DisplayName("남은 상품을 모두 취소하면 배송비도 환불하고, 단순 변심 반품은 반품 배송비를 뺀다")
	void createClaim_refundAmount_includesFees() {
		givenClaimSaved();

		ReflectionTestUtils.setField(otherBrandItem, "status", OrderItemStatus.CANCELLED);
		ClaimCreateResponse cancel = claimService.createClaim(CUSTOMER_ID, UUID.randomUUID(),
			request(ClaimType.CANCEL, item(ITEM_ID, 2)));
		assertThat(cancel.getRefundAmount()).isEqualTo(PRICE * 2 + DELIVERY_FEE);

		ReflectionTestUtils.setField(orderItem, "status", OrderItemStatus.DELIVERED);
		ReflectionTestUtils.setField(orderItem, "deliveredAt", LocalDateTime.now());
		ClaimCreateResponse returned = claimService.createClaim(CUSTOMER_ID, UUID.randomUUID(),
			request(ClaimType.RETURN, item(ITEM_ID, 1)));
		assertThat(returned.getRefundAmount()).isEqualTo(PRICE - 3_000L);

		// 클레임 상품에는 배송비를 반영하지 않은 금액을 저장
		verify(claimItemRepository, times(2)).saveAll(claimItemsCaptor.capture());
		assertThat(claimItemsCaptor.getAllValues()).flatExtracting(items -> items)
			.extracting(ClaimItem::getRefundAmount)
			.containsExactly(PRICE * 2, PRICE);
	}

	@Test
	@DisplayName("반품 수거지를 입력하지 않으면 주문 배송지를, 입력하면 입력한 주소를 사용한다")
	void createClaim_pickupAddress_defaultsToDeliveryAddress() {
		givenClaimSaved();
		ReflectionTestUtils.setField(order, "deliveryInfo",
			DeliveryInfoSnapshot.of("홍길동", "010-1234-5678", "부산시 해운대구", null));
		ReflectionTestUtils.setField(orderItem, "status", OrderItemStatus.DELIVERED);
		ReflectionTestUtils.setField(orderItem, "deliveredAt", LocalDateTime.now());

		ClaimCreateRequest blankAddress = request(ClaimType.RETURN, item(ITEM_ID, 1));
		ReflectionTestUtils.setField(blankAddress, "pickupAddress", " ");
		claimService.createClaim(CUSTOMER_ID, UUID.randomUUID(), blankAddress);
		claimService.createClaim(CUSTOMER_ID, UUID.randomUUID(), request(ClaimType.RETURN, item(ITEM_ID, 1)));

		verify(claimRepository, times(2)).save(claimCaptor.capture());
		assertThat(claimCaptor.getAllValues()).extracting(Claim::getPickupAddress)
			.containsExactly("부산시 해운대구", "서울시 강남구");
	}

	@Test
	@DisplayName("다른 고객의 주문은 요청할 수 없다")
	void createClaim_otherCustomerOrder_throws() {
		assertRejected(2L, request(ClaimType.CANCEL, item(ITEM_ID, 1)), OrderErrorCode.ORDER_NOT_FOUND);
	}

	@Test
	@DisplayName("주문에 없는 상품은 요청할 수 없다")
	void createClaim_itemNotInOrder_throws() {
		assertRejected(request(ClaimType.CANCEL, item(999L, 1)), OrderErrorCode.ORDER_ITEM_NOT_FOUND);
	}

	@Test
	@DisplayName("이미 진행 중인 클레임이 있는 상품은 요청할 수 없다")
	void createClaim_activeClaim_throws() {
		given(claimItemRepository.findOrderItemIdListByClaimStatusIn(anyCollection(), anyCollection()))
			.willReturn(List.of(ITEM_ID));

		assertRejected(request(ClaimType.CANCEL, item(ITEM_ID, 1)), ClaimErrorCode.ACTIVE_CLAIM_EXISTS);
	}

	@Test
	@DisplayName("배송 완료 전 반품, 남은 수량 초과, 여러 브랜드 요청은 거절한다")
	void createClaim_invalidItems_throws() {
		assertRejected(request(ClaimType.RETURN, item(ITEM_ID, 1)), ClaimErrorCode.ORDER_ITEM_NOT_CLAIMABLE);
		assertRejected(request(ClaimType.CANCEL, item(ITEM_ID, 3)), ClaimErrorCode.CLAIM_QUANTITY_EXCEEDED);
		assertRejected(request(ClaimType.CANCEL, item(ITEM_ID, 1), item(OTHER_BRAND_ITEM_ID, 1)),
			ClaimErrorCode.MULTIPLE_BRANDS_NOT_ALLOWED);
	}

	@Test
	@DisplayName("예상 환불 금액은 반품이면 배송비를 빼고, 교환이면 0원이며 단순 변심 교환은 거절한다")
	void findClaimEstimate_returnAndExchange() {
		given(orderRepository.findByIdAndCustomerId(ORDER_ID, CUSTOMER_ID)).willReturn(Optional.of(order));
		ReflectionTestUtils.setField(orderItem, "status", OrderItemStatus.DELIVERED);
		ReflectionTestUtils.setField(orderItem, "deliveredAt", LocalDateTime.now());

		ClaimEstimateResponse returned = claimService.findClaimEstimate(CUSTOMER_ID,
			estimateRequest(ClaimType.RETURN, ClaimReasonType.CHANGE_OF_MIND));
		assertThat(returned.getShippingFee()).isEqualTo(3_000L);
		assertThat(returned.getRefundAmount()).isEqualTo(PRICE - 3_000L);

		ClaimEstimateResponse exchanged = claimService.findClaimEstimate(CUSTOMER_ID,
			estimateRequest(ClaimType.EXCHANGE, ClaimReasonType.DEFECT));
		assertThat(exchanged.getDiscountAmount()).isZero();
		assertThat(exchanged.getRefundAmount()).isZero();

		assertThatThrownBy(() -> claimService.findClaimEstimate(CUSTOMER_ID,
			estimateRequest(ClaimType.EXCHANGE, ClaimReasonType.CHANGE_OF_MIND)))
			.extracting("errorCode").isEqualTo(ClaimErrorCode.EXCHANGE_REASON_NOT_ALLOWED);
	}

	@Test
	@DisplayName("요청 상태의 클레임만 철회할 수 있다")
	void withdrawClaim_onlyRequested() {
		Claim claim = Claim.create(ORDER_ID, CUSTOMER_ID, BRAND_ID, ClaimType.CANCEL, ClaimReasonType.CHANGE_OF_MIND,
			null, null, PRICE, "key", "hash");
		given(claimRepository.findByIdAndCustomerIdForUpdate(CLAIM_ID, CUSTOMER_ID)).willReturn(Optional.of(claim));

		assertThat(claimService.withdrawClaim(CUSTOMER_ID, CLAIM_ID).getStatus()).isEqualTo(ClaimStatus.WITHDRAWN);

		assertThatThrownBy(() -> claimService.withdrawClaim(CUSTOMER_ID, CLAIM_ID))
			.extracting("errorCode").isEqualTo(ClaimErrorCode.INVALID_CLAIM_STATUS);
	}

	private void givenClaimSaved() {
		given(claimRepository.save(any(Claim.class))).willAnswer(invocation -> {
			Claim claim = invocation.getArgument(0);
			ReflectionTestUtils.setField(claim, "id", CLAIM_ID);
			assertThat(claim.getBrandId()).isEqualTo(BRAND_ID);
			return claim;
		});
	}

	private void assertRejected(ClaimCreateRequest request, ErrorCode errorCode) {
		assertRejected(CUSTOMER_ID, request, errorCode);
	}

	private void assertRejected(Long customerId, ClaimCreateRequest request, ErrorCode errorCode) {
		assertThatThrownBy(() -> claimService.createClaim(customerId, UUID.randomUUID(), request))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(errorCode);
		verify(claimRepository, never()).save(any());
		verify(claimItemRepository, never()).saveAll(any());
	}

	private ClaimCreateRequest request(ClaimType claimType, ClaimItemRequest... items) {
		ClaimCreateRequest request = new ClaimCreateRequest();
		ReflectionTestUtils.setField(request, "orderId", ORDER_ID);
		ReflectionTestUtils.setField(request, "claimType", claimType);
		ReflectionTestUtils.setField(request, "claimReasonType", ClaimReasonType.CHANGE_OF_MIND);
		ReflectionTestUtils.setField(request, "pickupAddress", "서울시 강남구");
		ReflectionTestUtils.setField(request, "items", Arrays.asList(items));
		return request;
	}

	private ClaimEstimateRequest estimateRequest(ClaimType claimType, ClaimReasonType claimReasonType) {
		ClaimEstimateRequest request = new ClaimEstimateRequest();
		ReflectionTestUtils.setField(request, "orderId", ORDER_ID);
		ReflectionTestUtils.setField(request, "claimType", claimType);
		ReflectionTestUtils.setField(request, "claimReasonType", claimReasonType);
		ReflectionTestUtils.setField(request, "items", List.of(item(ITEM_ID, 1)));
		return request;
	}

	private ClaimItemRequest item(Long orderItemId, int quantity) {
		ClaimItemRequest item = new ClaimItemRequest();
		ReflectionTestUtils.setField(item, "orderItemId", orderItemId);
		ReflectionTestUtils.setField(item, "quantity", quantity);
		return item;
	}

	private OrderItem orderItem(Long id, Long brandId) {
		ProductSnapshot product = BeanUtils.instantiateClass(ProductSnapshot.class);
		ReflectionTestUtils.setField(product, "brandId", brandId);
		ReflectionTestUtils.setField(product, "unitPrice", PRICE);
		OrderItem orderItem = BeanUtils.instantiateClass(OrderItem.class);
		ReflectionTestUtils.setField(orderItem, "id", id);
		ReflectionTestUtils.setField(orderItem, "product", product);
		ReflectionTestUtils.setField(orderItem, "quantity", 2);
		ReflectionTestUtils.setField(orderItem, "status", OrderItemStatus.ORDERED);
		return orderItem;
	}
}
