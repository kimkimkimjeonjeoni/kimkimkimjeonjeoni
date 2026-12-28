package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminCustomerStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.request.AdminPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCustomerListGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminCustomerStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.service.AdminService;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

// 모든 관리자가 접속 가능한 uri
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin")
public class AdminController {

	private final AdminService adminService;

	private static final int MAX_PAGE = 10000;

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
	public ResponseEntity<ApiResponse<Void>> updatePassword(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		AdminPasswordUpdateRequest request) {

		adminService.updatePassword(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok());

	}

	// 관리자 회원 상세 조회 (탈퇴한 회원도 조회 가능)
	@GetMapping("/customers/{customerId}")
	public ResponseEntity<ApiResponse<AdminCustomerGetResponse>> findCustomer(
		@PathVariable
		Long customerId) {
		AdminCustomerGetResponse response = adminService.findCustomer(customerId);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 회원 목록 검색 및 조회 (탈퇴한 회원도 조회 가능)
	@GetMapping("/customers")
	public ResponseEntity<ApiResponse<PageResponse<AdminCustomerListGetResponse>>> findCustomerList(
		@RequestParam(required = false)
		String keyword,
		@RequestParam(required = false)
		GradeName grade,
		@RequestParam(defaultValue = "DESC")
		Sort.Direction direction,
		@RequestParam(defaultValue = "0")
		@Min(0)
		@Max(MAX_PAGE)
		int page) {
		PageResponse<AdminCustomerListGetResponse> response = adminService.findCustomerList(keyword, grade, direction,
			page);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 회원 상태 변경
	@PatchMapping("/customers/{customerId}")
	public ResponseEntity<ApiResponse<AdminCustomerStatusUpdateResponse>> updateCustomerStatus(
		@PathVariable
		Long customerId,
		@Valid
		@RequestBody
		AdminCustomerStatusUpdateRequest request) {
		AdminCustomerStatusUpdateResponse response = adminService.updateCustomerStatus(customerId, request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

}
