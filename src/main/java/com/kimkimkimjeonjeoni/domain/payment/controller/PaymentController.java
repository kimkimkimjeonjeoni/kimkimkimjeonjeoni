package com.kimkimkimjeonjeoni.domain.payment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentConfirmRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;
import com.kimkimkimjeonjeoni.domain.payment.facade.PaymentFacade;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PaymentController {

	private final PaymentFacade paymentFacade;

	@PostMapping("/customer/payments/confirm")
	public ResponseEntity<ApiResponse<PaymentConfirmResponse>> confirmPayment(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		PaymentConfirmRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(paymentFacade.confirmPayment(authUser.getId(), request)));
	}
}
