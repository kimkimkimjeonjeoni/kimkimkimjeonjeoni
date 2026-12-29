package com.kimkimkimjeonjeoni.domain.order.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/orders")
public class OrderController {

	private final OrderFacade orderFacade;

	// 주문 생성 (Idempotency-Key: 주문서마다 만든 UUID, 재시도할 때는 같은 값을 보낸다)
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
}
