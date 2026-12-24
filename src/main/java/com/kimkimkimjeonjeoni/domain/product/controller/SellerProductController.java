package com.kimkimkimjeonjeoni.domain.product.controller;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductCreateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductPriceUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductStockUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.SellerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.service.SellerProductService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// /seller/** 는 SecurityConfig 에서 SELLER 권한만 접근 가능, 셀러 ID 는 토큰에서 꺼낸다
@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/products")
public class SellerProductController {

	private final SellerProductService sellerProductService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<SellerProductResponse>>> findMyProductList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@RequestParam(required = false)
		ProductStatus status,
		@PageableDefault(sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(
			ApiResponse.ok(sellerProductService.findMyProductList(authUser.getId(), status, pageable)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<SellerProductResponse>> createProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		ProductCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(sellerProductService.createProduct(authUser.getId(), request)));
	}

	@PatchMapping("/{productId}")
	public ResponseEntity<ApiResponse<SellerProductResponse>> updateProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId,
		@Valid
		@RequestBody
		ProductUpdateRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(sellerProductService.updateProduct(authUser.getId(), productId, request)));
	}

	@PatchMapping("/{productId}/price")
	public ResponseEntity<ApiResponse<SellerProductResponse>> updateProductPrice(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId,
		@Valid
		@RequestBody
		ProductPriceUpdateRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(sellerProductService.updateProductPrice(authUser.getId(), productId, request)));
	}

	@PatchMapping("/{productId}/stock")
	public ResponseEntity<ApiResponse<SellerProductResponse>> updateProductStock(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId,
		@Valid
		@RequestBody
		ProductStockUpdateRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(sellerProductService.updateProductStock(authUser.getId(), productId, request)));
	}

	@DeleteMapping("/{productId}")
	public ResponseEntity<ApiResponse<Void>> removeProduct(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long productId) {
		sellerProductService.removeProduct(authUser.getId(), productId);
		return ResponseEntity.ok(ApiResponse.ok());
	}
}
