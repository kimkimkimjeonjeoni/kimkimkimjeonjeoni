package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminLoginRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminLoginResponse;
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
}
