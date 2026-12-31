package com.kimkimkimjeonjeoni.domain.claim.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.RefundUnconfirmedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.brand.service.BrandService;
import com.kimkimkimjeonjeoni.domain.claim.component.ClaimRefundProcessor;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimSearchRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimDetailResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimItemResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimListResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimItemRepository;
import com.kimkimkimjeonjeoni.domain.claim.repository.ClaimRepository;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerClaimService {

	private final PaymentIssueService paymentIssueService;
	private final ClaimRefundProcessor claimRefundProcessor;
	private final ClaimRepository claimRepository;
	private final ClaimItemRepository claimItemRepository;
	private final OrderItemRepository orderItemRepository;
	private final BrandService brandService;
	private final OrderService orderService;

	// 셀러 클레임 목록 조회
	public PageResponse<SellerClaimListResponse> findClaimList(Long sellerId, SellerClaimSearchRequest request) {
		Long brandId = brandService.findBrandId(sellerId);
		Page<Claim> claims = claimRepository.findSellerClaimList(brandId, request.getClaimType(), request.getStatus(),
			request.toPageable());

		List<Long> claimIds = claims.stream().map(Claim::getId).toList();
		Map<Long, List<SellerClaimItemResponse>> itemsByClaimId = findItemsByClaimId(claimIds);

		return PageResponse.from(claims,
			claim -> SellerClaimListResponse.of(claim, itemsByClaimId.getOrDefault(claim.getId(), List.of())));
	}

	// 셀러 클레임 상세 조회 (다른 브랜드의 클레임은 있는지도 알 수 없게 404로 응답한다)
	public SellerClaimDetailResponse findClaim(Long sellerId, Long claimId) {
		Long brandId = brandService.findBrandId(sellerId);
		Claim claim = claimRepository.findByIdAndBrandId(claimId, brandId)
			.orElseThrow(() -> new BusinessException(ClaimErrorCode.CLAIM_NOT_FOUND));

		String orderNumber = orderService.findOrder(claim.getOrderId()).getOrderNumber();
		List<SellerClaimItemResponse> items = findItemsByClaimId(List.of(claimId)).getOrDefault(claimId, List.of());

		return SellerClaimDetailResponse.of(claim, orderNumber, items);
	}

	// 셀러 클레임 상태 변경 (승인, 수거, 검수, 거절)
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public SellerClaimStatusUpdateResponse updateClaimStatus(Long sellerId, Long claimId,
		SellerClaimStatusUpdateRequest request) {
		Long brandId = brandService.findBrandId(sellerId);

		if (request.getStatus() == ClaimStatus.COMPLETED) {
			return SellerClaimStatusUpdateResponse.from(completeClaim(brandId, claimId));
		}

		Claim claim = claimRepository.findByIdAndBrandIdForUpdate(claimId, brandId)
			.orElseThrow(() -> new BusinessException(ClaimErrorCode.CLAIM_NOT_FOUND));

		// 환불 결과를 확인 중이면 이미 환불됐을 수 있으므로 거절할 수 없다
		if (request.getStatus() == ClaimStatus.REJECTED
			&& paymentIssueService.hasUnconfirmedRefund(claim.getOrderId())) {
			throw new BusinessException(PaymentErrorCode.REFUND_CHECKING);
		}

		claim.updateStatusBySeller(request.getStatus(), request.getRejectReason());

		return SellerClaimStatusUpdateResponse.from(claim);
	}

	// 클레임마다 따로 조회하지 않도록 클레임 상품과 주문 상품을 각각 IN 한 번으로 조회한다
	private Map<Long, List<SellerClaimItemResponse>> findItemsByClaimId(List<Long> claimIds) {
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
					claimItem -> SellerClaimItemResponse.of(claimItem, orderItemById.get(claimItem.getOrderItemId())),
					Collectors.toList())));
	}

	// 검수 완료 (반품은 환불까지, 교환은 완료만)
	private Claim completeClaim(Long brandId, Long claimId) {
		Long orderId = claimRepository.findOrderIdByIdAndBrandId(claimId, brandId)
			.orElseThrow(() -> new BusinessException(ClaimErrorCode.CLAIM_NOT_FOUND));
		Order order = orderService.findOrderForUpdate(orderId);
		Claim claim = claimRepository.findByIdAndBrandIdForUpdate(claimId, brandId)
			.orElseThrow(() -> new BusinessException(ClaimErrorCode.CLAIM_NOT_FOUND));

		// 취소는 셀러가 처리하지 않는다
		if (claim.getClaimType() == ClaimType.CANCEL) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM_STATUS);
		}

		LocalDateTime now = LocalDateTime.now();
		if (claim.getClaimType() == ClaimType.RETURN) {
			List<ClaimItem> claimItems = claimItemRepository.findAllByClaimIdInOrderByIdAsc(List.of(claimId));
			refundReturnClaim(order, claim, claimItems, now);
		} else {
			claim.complete(now);
		}
		return claim;
	}

	// 반품 환불
	private void refundReturnClaim(Order order, Claim claim, List<ClaimItem> claimItems, LocalDateTime now) {
		try {
			claimRefundProcessor.refund(order, claim, claimItems, now);
		} catch (RefundUnconfirmedException e) {
			paymentIssueService.recordRefundUnconfirmed(order.getId(), e.getPortonePaymentId(), e.getAmount(),
				e.getReason(), e.getIdempotencyKey(), null, "PortOne 반품 환불 결과를 확인하지 못함");
			throw e;
		}
	}
}
