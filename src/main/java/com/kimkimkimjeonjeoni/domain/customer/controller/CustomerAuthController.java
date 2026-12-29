package com.kimkimkimjeonjeoni.domain.customer.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLoginRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLogoutRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerSignupRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerTokenReissueRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerLoginResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerSignupResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerTokenReissueResponse;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerAuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/auth")
public class CustomerAuthController {

	// 속성
	private final CustomerAuthService customerAuthService;

	// 회원가입
	@PostMapping("/signup")
	public ResponseEntity<ApiResponse<CustomerSignupResponse>> signup(
		@Valid
		@RequestBody
		CustomerSignupRequest request) {

		CustomerSignupResponse response = customerAuthService.signup(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	// 회원 로그인
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<CustomerLoginResponse>> login(
		@Valid
		@RequestBody
		CustomerLoginRequest request) {

		CustomerLoginResponse response = customerAuthService.login(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 토큰 재발급
	@PostMapping("/reissue")
	public ResponseEntity<ApiResponse<CustomerTokenReissueResponse>> reissueToken(
		@Valid
		@RequestBody
		CustomerTokenReissueRequest request) {

		CustomerTokenReissueResponse response = customerAuthService.reissueToken(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 로그아웃
	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(
		@Valid
		@RequestBody
		CustomerLogoutRequest request) {
		customerAuthService.logout(request);

		return ResponseEntity.ok(ApiResponse.ok());
	}

}
