package com.kimkimkimjeonjeoni.domain.product.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;

import lombok.RequiredArgsConstructor;

// 상품 조회는 SecurityConfig 의 PUBLIC_GET_URLS 에 있어서 비로그인 사용자도 GET 으로 조회할 수 있다
@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/products")
public class CustomerProductController {

	private final CustomerProductService customerProductService;

	// 정렬: ?sort=price,asc (가격 낮은순), ?sort=likeCount,desc (인기순), 기본은 최신순
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CustomerProductResponse>>> findProductList(
		@RequestParam(required = false)
		Long categoryId,
		@PageableDefault(sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(customerProductService.findProductList(categoryId, pageable)));
	}

	@GetMapping("/{productId}")
	public ResponseEntity<ApiResponse<CustomerProductResponse>> findProduct(
		@PathVariable
		Long productId) {
		return ResponseEntity.ok(ApiResponse.ok(customerProductService.findProduct(productId)));
	}
}
