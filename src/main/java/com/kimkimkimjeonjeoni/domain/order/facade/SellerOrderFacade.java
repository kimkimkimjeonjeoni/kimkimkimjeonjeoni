package com.kimkimkimjeonjeoni.domain.order.facade;

import java.time.LocalDateTime;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.brand.service.BrandService;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSummaryRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemDetailResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemListResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemSummaryResponse;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.order.service.SellerOrderService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerOrderFacade {

	private final ClaimService claimService;
	private final BrandService brandService;
	private final SellerOrderService sellerOrderService;
	private final OrderService orderService;
	private final PaymentIssueService paymentIssueService;

	// 기능 : 셀러 주문 상품 목록 페이지 조회
	public PageResponse<SellerOrderItemListResponse> findOrderItemList(Long sellerId,
		SellerOrderItemSearchRequest request) {
		Long brandId = brandService.findBrandId(sellerId);
		return PageResponse.from(sellerOrderService.findOrderItemList(brandId, request));
	}

	// 기능 : 셀러 주문 상품 상세 조회
	public SellerOrderItemDetailResponse findOrderItem(Long sellerId, Long orderItemId) {
		Long brandId = brandService.findBrandId(sellerId);
		return sellerOrderService.findOrderItem(brandId, orderItemId);
	}

	// 기능 : 주문 상품 상태별 개수
	public SellerOrderItemSummaryResponse findOrderItemSummary(Long sellerId, SellerOrderItemSummaryRequest request) {
		Long brandId = brandService.findBrandId(sellerId);
		return sellerOrderService.findOrderItemSummary(brandId, request);
	}

	// 기능 : 주문 상태 단계 변경
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public SellerOrderItemStatusUpdateResponse updateOrderItemStatus(Long sellerId, Long orderItemId,
		SellerOrderItemStatusUpdateRequest request) {

		// 1. 브랜드 + 주문 조회
		Long brandId = brandService.findBrandId(sellerId);
		Long orderId = orderService.findOrderIdOfSellerItem(brandId, orderItemId);

		// 2. 주문 잠그기 + 주문 상태가 바뀌었는지 검증
		Order order = orderService.findOrderForUpdate(orderId);
		if (!OrderStatus.PAID_STATUSES.contains(order.getStatus())) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_STATUS);
		}

		// 3. 클레임 검증
		if (claimService.hasActiveClaim(orderItemId)) {
			throw new BusinessException(OrderErrorCode.ORDER_ITEM_HAS_ACTIVE_CLAIM);
		}

		// 4. 환불 결과를 확인 중인 주문은 배송을 진행하지 않음
		if (paymentIssueService.hasUnconfirmedRefund(orderId)) {
			throw new BusinessException(PaymentErrorCode.REFUND_CHECKING);
		}

		// 5. 주문 상품 조회
		OrderItem orderItem = orderService.findOrderItem(orderId, orderItemId);

		// 6. 상태 변경
		orderItem.updateShippingStatus(request.getStatus(), LocalDateTime.now());

		return SellerOrderItemStatusUpdateResponse.from(orderItem);
	}
}
