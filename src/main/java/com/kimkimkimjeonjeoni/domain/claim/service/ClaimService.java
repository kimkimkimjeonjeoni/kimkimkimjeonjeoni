package com.kimkimkimjeonjeoni.domain.claim.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClaimService {

	private final OrderRepository orderRepository;
	private final ClaimRepository claimRepository;
	private final ClaimItemRepository claimItemRepository;

	// 진행 중인 클레임
	private static final Set<ClaimStatus> ACTIVE_STATUSES = Arrays.stream(ClaimStatus.values())
		.filter(ClaimStatus::isActive)
		.collect(Collectors.toUnmodifiableSet());
	private final OrderService orderService;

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
		Map<Long, OrderItem> orderItems = findRequestedOrderItemMap(order.getId(), request.getItems());
		validateOrderItemsClaimable(request, orderItems);

		// 3. 같은 브랜드 상품만 클레임 가능
		Long brandId = findBrandId(orderItems);

		// 4. 클레임 저장
		Claim claim = claimRepository.save(Claim.create(
			order.getId(),
			customerId,
			brandId,
			request.getClaimType(),
			request.getClaimReasonType(),
			request.getReason(),
			request.getPickupAddress()));

		// 5. 클레임 상품 저장
		claimItemRepository.saveAll(request.getItems().stream()
			.map(item -> ClaimItem.create(
				claim.getId(),
				item.getOrderItemId(),
				item.getQuantity()
			)).toList());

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
	private Map<Long, OrderItem> findRequestedOrderItemMap(Long orderId, List<ClaimItemRequest> items) {
		Map<Long, OrderItem> orderItems = orderService.findOrderItemList(orderId).stream()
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
