package com.kimkimkimjeonjeoni.domain.claim.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimItemRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClaimService {

	private final OrderService orderService;
	private final ClaimRepository claimRepository;
	private final ClaimItemRepository claimItemRepository;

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
	public ClaimCreateResponse createClaim(Long customerId, ClaimCreateRequest request) {

		// 1. 주문 조회 + 검증
		Order order = orderService.findMyOrderForUpdate(customerId, request.getOrderId());
		validateOrderClaimable(order);

		// 2. 주문 상품 조회 + 검증
		List<OrderItem> allOrderItems = orderService.findOrderItemList(order.getId());
		Map<Long, OrderItem> orderItems = findRequestedOrderItemMap(allOrderItems, request.getItems());
		validateOrderItemsClaimable(request, orderItems);

		// 3. 같은 브랜드 상품만 클레임 가능
		Long brandId = findBrandId(orderItems);

		// 4. 환불 금액 계산 (남은 상품을 모두 취소하면 배송비도 환불)
		Map<Long, Long> itemRefundAmounts = calculateItemRefundAmounts(request, orderItems);
		long totalRefundAmount = itemRefundAmounts.values().stream().mapToLong(Long::longValue).sum();
		if (isWholeOrderCancelled(request, allOrderItems)) {
			totalRefundAmount += order.getDeliveryFee();
		}

		// 5. 클레임 저장
		Claim claim = claimRepository.save(Claim.create(
			order.getId(),
			customerId,
			brandId,
			request.getClaimType(),
			request.getClaimReasonType(),
			request.getReason(),
			request.getPickupAddress(),
			totalRefundAmount));

		// 6. 클레임 상품 저장
		claimItemRepository.saveAll(request.getItems().stream()
			.map(item -> ClaimItem.create(
				claim.getId(),
				item.getOrderItemId(),
				item.getQuantity(),
				itemRefundAmounts.get(item.getOrderItemId())))
			.toList());

		return ClaimCreateResponse.from(claim);
	}

	// ====================== Helper ================================

	// 결제 완료된 주문만 클레임 가능
	private void validateOrderClaimable(Order order) {
		if (!order.isPaid()) {
			throw new BusinessException(ClaimErrorCode.ORDER_NOT_CLAIMABLE);
		}
	}

	// 상품마다 클레임 가능한지 검증
	private void validateOrderItemsClaimable(ClaimCreateRequest request, Map<Long, OrderItem> orderItems) {
		Set<Long> activeClaimItemIds = findActiveClaimOrderItemIds(orderItems.keySet());
		for (ClaimItemRequest item : request.getItems()) {
			OrderItem orderItem = orderItems.get(item.getOrderItemId());
			if (!isClaimable(request.getClaimType(), orderItem)) {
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

	// 상품별 환불 금액 ( Map<주문 상품 ID, 금액>, 교환은 환불 없음 )
	private Map<Long, Long> calculateItemRefundAmounts(ClaimCreateRequest request, Map<Long, OrderItem> orderItems) {
		return request.getItems().stream()
			.collect(Collectors.toMap(ClaimItemRequest::getOrderItemId,
				item -> request.getClaimType() == ClaimType.EXCHANGE ? 0L
					: orderItems.get(item.getOrderItemId()).calculateRefundAmount(item.getQuantity())));
	}

	// 이번 취소로 주문의 모든 상품이 취소되는지
	private boolean isWholeOrderCancelled(ClaimCreateRequest request, List<OrderItem> allOrderItems) {
		if (request.getClaimType() != ClaimType.CANCEL) {
			return false;
		}
		Map<Long, Integer> quantities = request.getItems().stream()
			.collect(Collectors.toMap(ClaimItemRequest::getOrderItemId, ClaimItemRequest::getQuantity));
		return allOrderItems.stream()
			.allMatch(orderItem -> orderItem.getStatus() == OrderItemStatus.CANCELLED
				|| Objects.equals(quantities.get(orderItem.getId()), orderItem.getRemainingQuantity()));
	}

	private boolean isClaimable(ClaimType claimType, OrderItem orderItem) {
		return claimType == ClaimType.CANCEL ? orderItem.isCancellable() : orderItem.isReturnable();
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

}
