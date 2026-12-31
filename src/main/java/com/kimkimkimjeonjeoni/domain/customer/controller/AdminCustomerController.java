package com.kimkimkimjeonjeoni.domain.customer.controller;

import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.AdminCustomerStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.AdminCustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.AdminCustomerListGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.AdminCustomerStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.service.AdminCustomerService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

// 관리자 회원 관리 (모든 관리자가 접속 가능한 uri)
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/customers")
public class AdminCustomerController {

	private final AdminCustomerService adminCustomerService;

	private static final int MAX_PAGE = 10000;

	// 관리자 회원 상세 조회 (탈퇴한 회원도 조회 가능)
	@GetMapping("/{customerId}")
	public ResponseEntity<ApiResponse<AdminCustomerGetResponse>> findCustomer(
		@PathVariable
		Long customerId) {
		AdminCustomerGetResponse response = adminCustomerService.findCustomer(customerId);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 회원 목록 검색 및 조회 (탈퇴한 회원도 조회 가능)
	@GetMapping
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
		PageResponse<AdminCustomerListGetResponse> response = adminCustomerService.findCustomerList(keyword, grade,
			direction, page);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 관리자 회원 상태 변경
	@PatchMapping("/{customerId}/status")
	public ResponseEntity<ApiResponse<AdminCustomerStatusUpdateResponse>> updateCustomerStatus(
		@PathVariable
		Long customerId,
		@Valid
		@RequestBody
		AdminCustomerStatusUpdateRequest request) {
		AdminCustomerStatusUpdateResponse response = adminCustomerService.updateCustomerStatus(customerId, request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
