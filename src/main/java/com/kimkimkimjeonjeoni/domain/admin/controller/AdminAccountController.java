package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminCreateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordResetRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCreateResponse;
import com.kimkimkimjeonjeoni.domain.admin.service.AdminService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 슈펴관리자만 접속 가능한 uri
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/accounts")
public class AdminAccountController {

	private final AdminService adminService;

	// 관리자 계정 생성 (super)
	@PostMapping
	public ResponseEntity<ApiResponse<AdminCreateResponse>> createAdmin(
		@Valid
		@RequestBody
		AdminCreateRequest request) {

		AdminCreateResponse response = adminService.createAdmin(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	// 관리자 비밀번호 초기화
	@PostMapping("{adminId}/password-reset")
	public ResponseEntity<ApiResponse<Void>> resetPassword(
		@PathVariable
		Long adminId,
		@Valid
		@RequestBody
		AdminPasswordResetRequest request) {
		adminService.resetPassword(adminId, request);

		return ResponseEntity.ok(ApiResponse.ok());
	}
}
