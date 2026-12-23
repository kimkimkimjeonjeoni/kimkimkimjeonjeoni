package com.kimkimkimjeonjeoni.domain.customer.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLoginRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerLoginResponse;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerAuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/auth")
public class CustomerAuthController {

	// 속성
	private final CustomerAuthService customerAuthService;

	// 회원 로그인
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<CustomerLoginResponse>> login(
		@Valid
		@RequestBody
		CustomerLoginRequest request) {

		CustomerLoginResponse response = customerAuthService.login(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
