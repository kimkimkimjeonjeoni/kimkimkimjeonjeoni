package com.kimkimkimjeonjeoni.domain.claim.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.RefundUnconfirmedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.claim.component.ClaimRefundProcessor;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimEstimateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimItemRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimReplayRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimSearchRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimDetailResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimEstimateResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimItemResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimListResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimWithdrawResponse;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClaimService {

	private final ObjectMapper objectMapper;
	private final OrderService orderService;
	private final PaymentIssueService paymentIssueService;
	private final ClaimRepository claimRepository;
	private final OrderItemRepository orderItemRepository;
	private final ClaimItemRepository claimItemRepository;
	private final ClaimRefundProcessor claimRefundProcessor;

	// 진행 중인 클레임
	private static final Set<ClaimStatus> ACTIVE_STATUSES = Arrays.stream(ClaimStatus.values())
		.filter(ClaimStatus::isActive)
		.collect(Collectors.toUnmodifiableSet());

	// 기능 : 주문 상품에 진행 중인 클레임 있는지
	public boolean hasActiveClaim(Long orderItemId) {
		return claimItemRepository.existsByOrderItemIdAndClaimStatusIn(orderItemId, ACTIVE_STATUSES);
	}

	// 기능 : 주문 상품 중 진행 중인 클레임 있는 상품 ID
	public Set<Long> findActiveClaimOrderItemIds(Collection<Long> orderItemIds) {
		if (orderItemIds.isEmpty()) {
			return Set.of();
		}
		return new HashSet<>(claimItemRepository.findOrderItemIdListByClaimStatusIn(orderItemIds, ACTIVE_STATUSES));
	}

	// 기능 : 클레임 생성 (주문 잠금)
	@Transactional
	public ClaimCreateResponse createClaim(Long customerId, UUID idempotencyKey, ClaimCreateRequest request) {
		return create(customerId, idempotencyKey, request, false);
	}

	// 기능 : 결과를 확인하지 못한 취소 다시 실행
	// 잠금을 기다리는 동안 바뀐 이슈를 읽도록 READ_COMMITTED 사용
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public ClaimCreateResponse replayClaim(Long issueId) {
		// 1. 주문 잠금
		orderService.findOrderForUpdate(paymentIssueService.findIssueOrderId(issueId));

		// 2. 이슈 읽음
		ClaimReplayRequest replayRequest = objectMapper.readValue(
			paymentIssueService.findReplayRequest(issueId), ClaimReplayRequest.class);

		return create(replayRequest.getCustomerId(), UUID.fromString(replayRequest.getIdempotencyKey()),
			replayRequest.getRequest(), true);
	}

	// 기능 : 클레임 목록 조회
	public PageResponse<ClaimListResponse> findClaimList(Long customerId, ClaimSearchRequest request) {
		Page<Claim> claims = claimRepository.findAllByCustomerId(customerId, request.toPageable());

		List<Long> claimIds = claims.stream().map(Claim::getId).toList();
		Map<Long, List<ClaimItemResponse>> itemsByClaimId = findItemsByClaimId(claimIds);

		return PageResponse.from(
			claims,
			claim -> ClaimListResponse.of(claim, itemsByClaimId.getOrDefault(claim.getId(), List.of())));
	}

	// 기능 : 클레임 상세 조회
	public ClaimDetailResponse findClaim(Long customerId, Long claimId) {
		Claim claim = claimRepository.findByIdAndCustomerId(claimId, customerId)
			.orElseThrow(() -> new BusinessException(ClaimErrorCode.CLAIM_NOT_FOUND));

		String orderNumber = orderService.findOrder(claim.getOrderId()).getOrderNumber();
		List<ClaimItemResponse> items = findItemsByClaimId(List.of(claimId)).getOrDefault(claimId, List.of());

		return ClaimDetailResponse.of(claim, orderNumber, items);
	}

	// 기능 : 클레임 예상 환불 금액 조회
	public ClaimEstimateResponse findClaimEstimate(Long customerId, ClaimEstimateRequest request) {
		LocalDateTime now = LocalDateTime.now();

		// 1. 사유 검증 + 주문 조회 + 클레임 가능한지 검증
		Claim.validateExchangeReason(request.getClaimType(), request.getClaimReasonType());
		Order order = orderService.findMyOrder(customerId, request.getOrderId());
		validateOrderClaimable(order);

		// 2. 주문 상품 조회 + 검증
		List<OrderItem> allOrderItems = orderService.findOrderItemList(order.getId());
		Map<Long, OrderItem> orderItems = findRequestedOrderItemMap(allOrderItems, request.getItems());
		validateOrderItemsClaimable(request.getClaimType(), request.getItems(), orderItems, now);

		// 3. 같은 브랜드 상품인지 검증
		findBrandId(orderItems);

		// 4. 금액 계산
		long productAmount = request.getItems()
			.stream()
			.mapToLong(item -> orderItems.get(item.getOrderItemId()).getProduct().getUnitPrice() * item.getQuantity())
			.sum();
		long itemRefundAmount = sumAmounts(
			calculateItemRefundAmounts(request.getClaimType(), request.getItems(), orderItems));
		long discountAmount = request.getClaimType() == ClaimType.EXCHANGE ? 0 : productAmount - itemRefundAmount;
		long deliveryFeeRefund = calculateDeliveryFeeRefund(request.getClaimType(), request.getItems(), order,
			allOrderItems);
		long shippingFee = Claim.calculateShippingFee(request.getClaimType(), request.getClaimReasonType());
		long refundAmount = Claim.calculateRefundAmount(request.getClaimType(), itemRefundAmount + deliveryFeeRefund,
			shippingFee);

		return ClaimEstimateResponse.of(productAmount, discountAmount, shippingFee, deliveryFeeRefund, refundAmount);
	}

	// 기능 : 클레임 철회
	@Transactional
	public ClaimWithdrawResponse withdrawClaim(Long customerId, Long claimId) {
		Claim claim = claimRepository.findByIdAndCustomerIdForUpdate(claimId, customerId).orElseThrow(
			() -> new BusinessException(ClaimErrorCode.CLAIM_NOT_FOUND));
		claim.withdraw();
		return ClaimWithdrawResponse.from(claim);
	}

	// ====================== Helper ================================

	// 같은 멱등성 키로 이미 만든 클레임 (내용이 다르면 거절)
	private Optional<Claim> findDuplicateClaim(Long customerId, UUID idempotencyKey, String requestHash) {
		Optional<Claim> claim = claimRepository.findByCustomerIdAndIdempotencyKey(customerId,
			idempotencyKey.toString());
		if (claim.isPresent() && !claim.get().isCreatedBy(requestHash)) {
			throw new BusinessException(ClaimErrorCode.IDEMPOTENCY_KEY_REUSED);
		}
		return claim;
	}

	// 수거지를 입력하지 않으면 주문 배송지로 (취소는 수거 없음)
	private String findPickupAddress(ClaimCreateRequest request, Order order) {
		String pickupAddress = request.getPickupAddress();
		if (request.getClaimType().isPickupRequired() && (pickupAddress == null || pickupAddress.isBlank())) {
			return order.getDeliveryInfo().getAddress();
		}
		return pickupAddress;
	}

	// 결제 완료된 주문만 클레임 가능
	private void validateOrderClaimable(Order order) {
		if (!order.isPaid()) {
			throw new BusinessException(ClaimErrorCode.ORDER_NOT_CLAIMABLE);
		}
	}

	// 상품마다 클레임 가능한지 검증
	private void validateOrderItemsClaimable(ClaimType claimType, List<ClaimItemRequest> items,
		Map<Long, OrderItem> orderItems, LocalDateTime now) {
		Set<Long> activeClaimItemIds = findActiveClaimOrderItemIds(orderItems.keySet());
		for (ClaimItemRequest item : items) {
			OrderItem orderItem = orderItems.get(item.getOrderItemId());
			if (!isClaimable(claimType, orderItem, now)) {
				throw new BusinessException(ClaimErrorCode.ORDER_ITEM_NOT_CLAIMABLE);
			}
			if (activeClaimItemIds.contains(orderItem.getId())) {
				throw new BusinessException(ClaimErrorCode.ACTIVE_CLAIM_EXISTS);
			}
			if (item.getQuantity() > orderItem.getRemainingQuantity()) {
				throw new BusinessException(ClaimErrorCode.CLAIM_QUANTITY_EXCEEDED);
			}
		}
	}

	// 환불 결과를 확인 중인 주문
	private void validateNoUnconfirmedRefund(Long orderId) {
		if (paymentIssueService.hasUnconfirmedRefund(orderId)) {
			throw new BusinessException(PaymentErrorCode.REFUND_CHECKING);
		}
	}

	// 요청한 주문 상품이 모두 이 주문의 상품인지 확인
	private Map<Long, OrderItem> findRequestedOrderItemMap(List<OrderItem> allOrderItems,
		List<ClaimItemRequest> items) {
		Map<Long, OrderItem> orderItems = allOrderItems.stream()
			.collect(Collectors.toMap(OrderItem::getId, Function.identity()));

		Map<Long, OrderItem> requested = new LinkedHashMap<>();
		for (ClaimItemRequest item : items) {
			OrderItem orderItem = orderItems.get(item.getOrderItemId());
			if (orderItem == null) {
				throw new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_FOUND);
			}
			if (requested.put(orderItem.getId(), orderItem) != null) {
				throw new BusinessException(ClaimErrorCode.DUPLICATE_CLAIM_ITEM);
			}
		}
		return requested;
	}

	// 클레임 상품과 주문 상품을 각각 IN 한 번으로 조회
	private Map<Long, List<ClaimItemResponse>> findItemsByClaimId(List<Long> claimIds) {
		if (claimIds.isEmpty()) {
			return Map.of();
		}
		List<ClaimItem> claimItems = claimItemRepository.findAllByClaimIdInOrderByIdAsc(claimIds);

		List<Long> orderItemIds = claimItems.stream().map(ClaimItem::getOrderItemId).distinct().toList();
		Map<Long, OrderItem> orderItemById = orderItemRepository.findAllById(orderItemIds).stream()
			.collect(Collectors.toMap(OrderItem::getId, Function.identity()));

		return claimItems.stream()
			.collect(Collectors.groupingBy(ClaimItem::getClaimId,
				Collectors.mapping(
					claimItem -> ClaimItemResponse.of(claimItem, orderItemById.get(claimItem.getOrderItemId())),
					Collectors.toList())));
	}

	// 상품별 환불 금액 ( Map<주문 상품 ID, 금액>, 교환은 환불 없음 )
	private Map<Long, Long> calculateItemRefundAmounts(ClaimType claimType, List<ClaimItemRequest> items,
		Map<Long, OrderItem> orderItems) {
		return items.stream()
			.collect(Collectors.toMap(ClaimItemRequest::getOrderItemId,
				item -> claimType == ClaimType.EXCHANGE ? 0L
					: orderItems.get(item.getOrderItemId()).calculateRefundAmount(item.getQuantity())));
	}

	private long sumAmounts(Map<Long, Long> amounts) {
		return amounts.values().stream().mapToLong(Long::longValue).sum();
	}

	// 남은 상품을 모두 취소하면 배송비도 환불
	private long calculateDeliveryFeeRefund(ClaimType claimType, List<ClaimItemRequest> items, Order order,
		List<OrderItem> allOrderItems) {
		return isWholeOrderCancelled(claimType, items, allOrderItems) ? order.getDeliveryFee() : 0;
	}

	// 이번 취소로 주문의 모든 상품이 취소되는지 (반품된 상품은 이미 배송됐으므로 제외)
	private boolean isWholeOrderCancelled(ClaimType claimType, List<ClaimItemRequest> items,
		List<OrderItem> allOrderItems) {
		if (claimType != ClaimType.CANCEL) {
			return false;
		}
		Map<Long, Integer> quantities = items.stream()
			.collect(Collectors.toMap(ClaimItemRequest::getOrderItemId, ClaimItemRequest::getQuantity));
		return allOrderItems.stream()
			.allMatch(orderItem -> orderItem.getStatus() == OrderItemStatus.CANCELLED
				|| Objects.equals(quantities.get(orderItem.getId()), orderItem.getRemainingQuantity()));
	}

	private boolean isClaimable(ClaimType claimType, OrderItem orderItem, LocalDateTime now) {
		return claimType == ClaimType.CANCEL ? orderItem.isCancellable() : orderItem.isReturnable(now);
	}

	// 클레임 하나는 한 브랜드의 상품만 처리
	private Long findBrandId(Map<Long, OrderItem> orderItems) {
		Set<Long> brandIds = orderItems.values().stream()
			.map(orderItem -> orderItem.getProduct().getBrandId())
			.collect(Collectors.toSet());
		if (brandIds.size() != 1) {
			throw new BusinessException(ClaimErrorCode.MULTIPLE_BRANDS_NOT_ALLOWED);
		}
		return brandIds.iterator().next();
	}

	// 취소 환불
	private void refundCancelClaim(Order order, Claim claim, List<ClaimItem> claimItems, Long customerId,
		UUID idempotencyKey, ClaimCreateRequest request, LocalDateTime now) {
		try {
			claimRefundProcessor.refund(order, claim, claimItems, now);
		} catch (RefundUnconfirmedException e) {
			String claimRequest = objectMapper.writeValueAsString(
				ClaimReplayRequest.of(customerId, idempotencyKey.toString(), request));
			paymentIssueService.recordRefundUnconfirmed(order.getId(), e.getPortonePaymentId(), e.getAmount(),
				e.getReason(), e.getIdempotencyKey(), claimRequest, "PortOne 취소 결과를 확인하지 못함");
			throw e;
		}
	}

	// 클레임 생성
	private ClaimCreateResponse create(Long customerId, UUID idempotencyKey, ClaimCreateRequest request,
		boolean replay) {
		LocalDateTime now = LocalDateTime.now();

		// 1. 주문 조회 + 잠금
		Order order = orderService.findMyOrderForUpdate(customerId, request.getOrderId());

		// 2. 중복 요청이면 이미 만든 클레임을 그대로 반환
		String requestHash = request.createHash();
		Optional<Claim> duplicate = findDuplicateClaim(customerId, idempotencyKey, requestHash);
		if (duplicate.isPresent()) {
			return ClaimCreateResponse.from(duplicate.get());
		}

		// 3. 주문 + 주문 상품 검증
		validateOrderClaimable(order);
		if (!replay) {
			validateNoUnconfirmedRefund(order.getId());
		}
		List<OrderItem> allOrderItems = orderService.findOrderItemList(order.getId());
		Map<Long, OrderItem> orderItems = findRequestedOrderItemMap(allOrderItems, request.getItems());
		validateOrderItemsClaimable(request.getClaimType(), request.getItems(), orderItems, now);

		// 4. 같은 브랜드 상품만 클레임 가능
		Long brandId = findBrandId(orderItems);

		// 5. 환불 금액 계산 (남은 상품을 모두 취소하면 배송비도 환불)
		Map<Long, Long> itemRefundAmounts = calculateItemRefundAmounts(request.getClaimType(), request.getItems(),
			orderItems);
		long totalRefundAmount = sumAmounts(itemRefundAmounts)
			+ calculateDeliveryFeeRefund(request.getClaimType(), request.getItems(), order, allOrderItems);

		// 6. 클레임 저장
		Claim claim = claimRepository.save(Claim.create(
			order.getId(),
			customerId,
			brandId,
			request.getClaimType(),
			request.getClaimReasonType(),
			request.getReason(),
			findPickupAddress(request, order),
			totalRefundAmount,
			idempotencyKey.toString(),
			requestHash));

		// 7. 클레임 상품 저장
		List<ClaimItem> claimItems = claimItemRepository.saveAll(request.getItems().stream()
			.map(item -> ClaimItem.create(
				claim.getId(),
				item.getOrderItemId(),
				item.getQuantity(),
				itemRefundAmounts.get(item.getOrderItemId())))
			.toList());

		// 8. 취소는 요청 즉시 환불 완료
		if (claim.getClaimType() == ClaimType.CANCEL) {
			refundCancelClaim(order, claim, claimItems, customerId, idempotencyKey, request, now);
		}

		return ClaimCreateResponse.from(claim);
	}
}
