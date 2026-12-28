package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminLoginRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminLogoutRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminTokenReissueRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminLoginResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminTokenReissueResponse;
import com.kimkimkimjeonjeoni.domain.admin.service.AdminAuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/auth")
public class AdminAuthController {

	// 속성
	private final AdminAuthService adminAuthService;

	// 관리자 로그인
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<AdminLoginResponse>> login(
		@Valid
		@RequestBody
		AdminLoginRequest request) {

		AdminLoginResponse response = adminAuthService.login(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 토큰 재발급
	@PostMapping("/reissue")
	public ResponseEntity<ApiResponse<AdminTokenReissueResponse>> reissueToken(
		@Valid
		@RequestBody
		AdminTokenReissueRequest request) {

		AdminTokenReissueResponse response = adminAuthService.reissueToken(request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 로그아웃
	@PostMapping("/logout")
	public ResponseEntity<ApiResponse<Void>> logout(
		@Valid
		@RequestBody
		AdminLogoutRequest request) {

		adminAuthService.logout(request);

		return ResponseEntity.ok(ApiResponse.ok());
	}
}
