package com.kimkimkimjeonjeoni.domain.product.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductApproveRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductRejectRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.AdminProductResponse;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.service.AdminProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// /admin/** 는 SecurityConfig 에서 ADMIN 권한만 접근 가능
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/products")
public class AdminProductController {

	private final AdminProductService adminProductService;

	// 기본은 승인 대기 목록, ?status=APPROVED / REJECTED 로 심사가 끝난 상품도 볼 수 있다
	// 오래 기다린 상품부터 심사하도록 등록순으로 보여준다
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<AdminProductResponse>>> findProductList(
		@RequestParam(defaultValue = "PENDING")
		ProductStatus status,
		@PageableDefault(sort = "id", direction = Sort.Direction.ASC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(adminProductService.findProductList(status, pageable)));
	}

	@PatchMapping("/{productId}/approve")
	@AdminLog(action = "PRODUCT_APPROVE", targetType = "PRODUCT", targetIdParam = "productId")
	public ResponseEntity<ApiResponse<AdminProductResponse>> approveProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId,
		@Valid
		@RequestBody
		ProductApproveRequest request) {
		return ResponseEntity
			.ok(ApiResponse.ok(adminProductService.approveProduct(authUser.getId(), productId, request)));
	}

	@PatchMapping("/{productId}/reject")
	@AdminLog(action = "PRODUCT_REJECT", targetType = "PRODUCT", targetIdParam = "productId")
	public ResponseEntity<ApiResponse<AdminProductResponse>> rejectProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId,
		@Valid
		@RequestBody
		ProductRejectRequest request) {
		return ResponseEntity
			.ok(ApiResponse.ok(adminProductService.rejectProduct(authUser.getId(), productId, request)));
	}
}
