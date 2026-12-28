package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminCreateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordResetRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminRoleUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCreateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetListResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminRoleUpdateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;
import com.kimkimkimjeonjeoni.domain.admin.service.AdminService;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

// 슈퍼관리자만 접속 가능한 uri
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/accounts")
public class AdminAccountController {

	private static final int MAX_PAGE = 10000;

	private final AdminService adminService;

	// 관리자 계정 생성 (super)
	@PostMapping
	@AdminLog(action = "ADMIN_CREATE", targetType = "ADMIN", targetIdField = "adminId")
	public ResponseEntity<ApiResponse<AdminCreateResponse>> createAdmin(
		@Valid
		@RequestBody
		AdminCreateRequest request) {

		AdminCreateResponse response = adminService.createAdmin(request);

		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	// 관리자 비밀번호 초기화
	@PostMapping("/{adminId}/password-reset")
	@AdminLog(action = "ADMIN_PASSWORD_RESET", targetType = "ADMIN", targetIdParam = "adminId")
	public ResponseEntity<ApiResponse<Void>> resetPassword(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long adminId,
		@Valid
		@RequestBody
		AdminPasswordResetRequest request) {
		adminService.resetPassword(authUser, adminId, request);

		return ResponseEntity.ok(ApiResponse.ok());
	}

	// 관리자 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<AdminGetListResponse>>> findAdminList(
		@RequestParam(required = false)
		AdminStatus status,
		@RequestParam(defaultValue = "DESC")
		Sort.Direction direction,
		@RequestParam(defaultValue = "0")
		@Min(0)
		@Max(MAX_PAGE)
		int page) {
		PageResponse<AdminGetListResponse> response = adminService.findAdminList(status, direction, page);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 권한 변경
	@PatchMapping("/{adminId}/role")
	@AdminLog(action = "ADMIN_ROLE_UPDATE", targetType = "ADMIN", targetIdParam = "adminId")
	public ResponseEntity<ApiResponse<AdminRoleUpdateResponse>> updateRole(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long adminId,
		@Valid
		@RequestBody
		AdminRoleUpdateRequest request) {
		AdminRoleUpdateResponse response = adminService.updateRole(authUser, adminId, request);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 활성/ 비활성
	@PatchMapping("/{adminId}/status")
	@AdminLog(action = "ADMIN_STATUS_UPDATE", targetType = "ADMIN", targetIdParam = "adminId")
	public ResponseEntity<ApiResponse<AdminStatusUpdateResponse>> updateStatus(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long adminId,
		@Valid
		@RequestBody
		AdminStatusUpdateRequest request) {
		AdminStatusUpdateResponse response = adminService.updateStatus(authUser, adminId, request);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
