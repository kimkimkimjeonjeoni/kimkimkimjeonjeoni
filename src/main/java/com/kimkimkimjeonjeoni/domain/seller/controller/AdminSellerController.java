package com.kimkimkimjeonjeoni.domain.seller.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerRejectRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSuspendRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerApplicationListResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerApproveResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerRejectResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSuspendResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerUnsuspendResponse;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.service.AdminSellerService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/sellers")
public class AdminSellerController {

	private final AdminSellerService adminSellerService;

	// 기본은 승인 대기, ?status=REJECTED 등으로 다른 상태도 볼 수 있다. 오래 기다린 신청부터(등록순)
	@GetMapping("/applications")
	public ResponseEntity<ApiResponse<PageResponse<SellerApplicationListResponse>>> findSellerApplicationList(
		@RequestParam(defaultValue = "PENDING")
		SellerStatus status,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(adminSellerService.findSellerApplicationList(status, pageable)));
	}

	@PostMapping("/{sellerId}/approve")
	@AdminLog(action = "SELLER_APPROVE", targetType = "SELLER", targetIdParam = "sellerId")
	public ResponseEntity<ApiResponse<SellerApproveResponse>> approveSeller(
		@PathVariable
		Long sellerId) {
		return ResponseEntity.ok(ApiResponse.ok(adminSellerService.approveSeller(sellerId)));
	}

	@PostMapping("/{sellerId}/reject")
	@AdminLog(action = "SELLER_REJECT", targetType = "SELLER", targetIdParam = "sellerId")
	public ResponseEntity<ApiResponse<SellerRejectResponse>> rejectSeller(
		@PathVariable
		Long sellerId,
		@Valid
		@RequestBody
		SellerRejectRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(adminSellerService.rejectSeller(sellerId, request)));
	}

	@PostMapping("/{sellerId}/suspend")
	@AdminLog(action = "SELLER_SUSPEND", targetType = "SELLER", targetIdParam = "sellerId")
	public ResponseEntity<ApiResponse<SellerSuspendResponse>> suspendSeller(
		@PathVariable
		Long sellerId,
		@Valid
		@RequestBody
		SellerSuspendRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(adminSellerService.suspendSeller(sellerId, request)));
	}

	@DeleteMapping("/{sellerId}/suspend")
	@AdminLog(action = "SELLER_UNSUSPEND", targetType = "SELLER", targetIdParam = "sellerId")
	public ResponseEntity<ApiResponse<SellerUnsuspendResponse>> unsuspendSeller(
		@PathVariable
		Long sellerId) {
		return ResponseEntity.ok(ApiResponse.ok(adminSellerService.unsuspendSeller(sellerId)));
	}
}
