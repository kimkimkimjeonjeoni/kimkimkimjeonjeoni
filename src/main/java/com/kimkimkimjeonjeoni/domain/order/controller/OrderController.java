package com.kimkimkimjeonjeoni.domain.order.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/orders")
public class OrderController {

	private final OrderFacade orderFacade;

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
