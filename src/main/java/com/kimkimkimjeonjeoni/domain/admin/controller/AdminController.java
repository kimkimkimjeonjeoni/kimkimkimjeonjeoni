package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.service.AdminService;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 모든 관리자가 접속 가능한 uri
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminController {

	private final AdminService adminService;

	// 본인 조회
	@GetMapping("/me")
	public ResponseEntity<ApiResponse<AdminGetResponse>> findAdmin(
		@AuthenticationPrincipal
		AuthUser authUser) {

		AdminGetResponse response = adminService.findAdmin(authUser);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 본인 비밀번호 변경
	@PatchMapping("/me/password")
	@PatchMapping("/password")
	@AdminLog(action = "ADMIN_MY_PASSWORD_UPDATE", targetType = "ADMIN")
	public ResponseEntity<ApiResponse<Void>> updatePassword(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		AdminPasswordUpdateRequest request) {

		adminService.updatePassword(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok());

	}
}
