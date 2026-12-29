package com.kimkimkimjeonjeoni.domain.order.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSummaryRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemDetailResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemListResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemSummaryResponse;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemStatusCount;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SellerOrderService {

	private final OrderItemRepository orderItemRepository;

	// 기능 : 주문 상품 목록 페이지 조회
	public Page<SellerOrderItemListResponse> findOrderItemList(Long brandId, SellerOrderItemSearchRequest request) {
		return orderItemRepository.findOrderItemList(brandId, request).map(SellerOrderItemListResponse::from);
	}

	// 기능 : 셀러 주문 상품 상세 조회
	public SellerOrderItemDetailResponse findOrderItem(Long brandId, Long orderItemId) {
		return orderItemRepository.findOrderItem(brandId, orderItemId, OrderStatus.PAID_STATUSES)
			.map(SellerOrderItemDetailResponse::from)
			.orElseThrow(() -> new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_FOUND));
	}

	// 기능 : 주문 상품 상태별 개수
	public SellerOrderItemSummaryResponse findOrderItemSummary(Long brandId, SellerOrderItemSummaryRequest request) {
		List<OrderItemStatusCount> statusCounts = orderItemRepository.countByStatus(brandId, OrderStatus.PAID_STATUSES,
			request.getStartDate().atStartOfDay(), request.getEndDate().plusDays(1).atStartOfDay());
		return SellerOrderItemSummaryResponse.from(statusCounts);
	}
}
