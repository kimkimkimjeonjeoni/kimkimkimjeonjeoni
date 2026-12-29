package com.kimkimkimjeonjeoni.domain.order.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSummaryRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemDetailResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemListResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.SellerOrderItemSummaryResponse;
import com.kimkimkimjeonjeoni.domain.order.facade.SellerOrderFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/order-items")
public class SellerOrderController {

	private final SellerOrderFacade sellerOrderFacade;

	// 셀러 주문 상품 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<SellerOrderItemListResponse>>> findOrderItemList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@ModelAttribute
		SellerOrderItemSearchRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(sellerOrderFacade.findOrderItemList(authUser.getId(), request)));
	}

	// 셀러 주문 상품 상세 조회
	@GetMapping("/{orderItemId}")
	public ResponseEntity<ApiResponse<SellerOrderItemDetailResponse>> findOrderItem(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long orderItemId) {
		return ResponseEntity.ok(ApiResponse.ok(sellerOrderFacade.findOrderItem(authUser.getId(), orderItemId)));
	}

	// 셀러 주문 상품 통계
	@GetMapping("/summary")
	public ResponseEntity<ApiResponse<SellerOrderItemSummaryResponse>> findOrderItemSummary(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@ModelAttribute
		SellerOrderItemSummaryRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(sellerOrderFacade.findOrderItemSummary(authUser.getId(), request)));
	}

	// 셀러 주문 상품 상태 변경
	@PatchMapping("/{orderItemId}/status")
	public ResponseEntity<ApiResponse<SellerOrderItemStatusUpdateResponse>> updateOrderItemStatus(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long orderItemId,
		@Valid
		@RequestBody
		SellerOrderItemStatusUpdateRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(sellerOrderFacade.updateOrderItemStatus(authUser.getId(), orderItemId, request)));

	}

}
