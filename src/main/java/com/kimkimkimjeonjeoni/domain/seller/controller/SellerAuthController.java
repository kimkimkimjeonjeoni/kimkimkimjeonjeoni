package com.kimkimkimjeonjeoni.domain.seller.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerLoginRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerLogoutRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerPasswordVerifyRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerReissueRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSignupRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerLoginResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerPasswordVerifyResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerReissueResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSignupResponse;
import com.kimkimkimjeonjeoni.domain.seller.service.SellerAuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/auth")
public class SellerAuthController {

	private final SellerAuthService sellerAuthService;

	@PostMapping("/signup")
	public ResponseEntity<ApiResponse<SellerSignupResponse>> signup(
		@Valid
		@RequestBody
		SellerSignupRequest request) {
		SellerSignupResponse response = sellerAuthService.signup(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	// 셀러 로그인
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<SellerLoginResponse>> login(
		@Valid
		@RequestBody
		SellerLoginRequest request) {

		SellerLoginResponse response = sellerAuthService.login(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 셀러 로그아웃
	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(
		@Valid
		@RequestBody
		SellerLogoutRequest request) {

		sellerAuthService.logout(request);

		return ResponseEntity.ok(ApiResponse.ok());
	}

	// 셀러 토큰 재발급
	@PostMapping("/reissue")
	public ResponseEntity<ApiResponse<SellerReissueResponse>> reissue(
		@Valid
		@RequestBody
		SellerReissueRequest request) {

		SellerReissueResponse response = sellerAuthService.reissue(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 비밀번호 찾기 (본인 확인): 일치하면 비밀번호 변경용 토큰을 준다
	@PostMapping("/password/verify")
	public ResponseEntity<ApiResponse<SellerPasswordVerifyResponse>> verifyPassword(
		@Valid
		@RequestBody
		SellerPasswordVerifyRequest request) {

		SellerPasswordVerifyResponse response = sellerAuthService.verifyPassword(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 비밀번호 변경: 본인 확인에서 받은 토큰으로 새 비밀번호를 저장한다
	@PatchMapping("/password")
	public ResponseEntity<ApiResponse<Void>> updatePassword(
		@Valid
		@RequestBody
		SellerPasswordUpdateRequest request) {

		sellerAuthService.updatePassword(request);

		return ResponseEntity.ok(ApiResponse.ok());
	}
}
