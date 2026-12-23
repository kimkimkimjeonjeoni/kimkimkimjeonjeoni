package com.kimkimkimjeonjeoni.domain.brand.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.brand.dto.request.BrandCreateRequest;
import com.kimkimkimjeonjeoni.domain.brand.dto.response.BrandDetailResponse;
import com.kimkimkimjeonjeoni.domain.brand.dto.response.BrandResponse;
import com.kimkimkimjeonjeoni.domain.brand.service.BrandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class BrandController {

	private final BrandService brandService;

	// 브랜드 목록 조회
	@GetMapping("/customer/brands")
	public ResponseEntity<ApiResponse<PageResponse<BrandResponse>>> getBrands(
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		PageResponse<BrandResponse> response = brandService.getBrands(pageable);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 브랜드 상세 조회 (단건)
	@GetMapping("/customer/brands/{brandId}")
	public ResponseEntity<ApiResponse<BrandDetailResponse>> getBrandDetail(
		@PathVariable
		Long brandId) {
		BrandDetailResponse response = brandService.getBrandDetail(brandId);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 브랜드 생성
	@PostMapping("/seller/brands")
	public ResponseEntity<ApiResponse<BrandResponse>> createBrand(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		BrandCreateRequest request) {
		BrandResponse response = brandService.createBrand(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
	}

	// 브랜드 삭제 (소프트 딜리트)
	@DeleteMapping("/seller/brands/{brandId}")
	public ResponseEntity<ApiResponse<Void>> deleteBrand(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long brandId) {
		brandService.deleteBrand(authUser.getId(), brandId);
		return ResponseEntity.ok(ApiResponse.ok(null));
	}

	// 브랜드 복구
	@PatchMapping("/seller/brands/{brandId}/restore")
	public ResponseEntity<ApiResponse<BrandResponse>> restoreBrand(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long brandId) {
		BrandResponse response = brandService.restoreBrand(authUser.getId(), brandId);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

}
