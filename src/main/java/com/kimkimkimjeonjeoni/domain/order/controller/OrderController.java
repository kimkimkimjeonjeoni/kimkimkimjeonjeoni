package com.kimkimkimjeonjeoni.domain.order.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/orders")
public class OrderController {

	private final OrderFacade orderFacade;

	// 주문서 미리 보기
	@GetMapping("/preview")
	public ResponseEntity<ApiResponse<OrderPreviewResponse>> findpOrderPreview(
		@AuthenticationPrincipal
		AuthUser authUser,
		@RequestParam(required = false)
		List<Long> cartItemIds,
		@RequestParam(required = false)
		Long platformCouponId) {
		return ResponseEntity.ok(
			ApiResponse.ok(orderFacade.findOrderPreview(authUser.getId(), cartItemIds, platformCouponId)));
	}

}
