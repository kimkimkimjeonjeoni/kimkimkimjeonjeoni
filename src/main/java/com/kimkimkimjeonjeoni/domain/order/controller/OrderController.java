package com.kimkimkimjeonjeoni.domain.order.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderDetailResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderItemConfirmResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderListResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/orders")
public class OrderController {

	private final OrderFacade orderFacade;

	// 주문 생성
	@PostMapping
	public ResponseEntity<ApiResponse<OrderCreateResponse>> createOrder(
		@AuthenticationPrincipal
		AuthUser authUser,
		@RequestHeader("Idempotency-Key")
		UUID idempotencyKey,
		@Valid
		@RequestBody
		OrderCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(orderFacade.createOrder(authUser.getId(), idempotencyKey, request)));
	}

	// 주문서 미리 보기
	@PostMapping("/preview")
	public ResponseEntity<ApiResponse<OrderPreviewResponse>> findOrderPreview(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		OrderPreviewRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(orderFacade.findOrderPreview(authUser.getId(), request)));
	}

	// 주문 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<OrderListResponse>>> findOrderList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@ModelAttribute
		OrderSearchRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(orderFacade.findOrderList(authUser.getId(), request)));
	}

	// 주문 상세 조회
	@GetMapping("/{orderId}")
	public ResponseEntity<ApiResponse<OrderDetailResponse>> findOrder(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long orderId) {
		return ResponseEntity.ok(ApiResponse.ok(orderFacade.findOrder(authUser.getId(), orderId)));
	}

	// 주문 상품 확정
	@PatchMapping("/{orderId}/items/{orderItemId}/confirm")
	public ResponseEntity<ApiResponse<OrderItemConfirmResponse>> confirmOrderItem(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long orderId,
		@PathVariable
		Long orderItemId) {
		return ResponseEntity.ok(ApiResponse.ok(orderFacade.confirmOrderItem(authUser.getId(), orderId, orderItemId)));
	}

}
