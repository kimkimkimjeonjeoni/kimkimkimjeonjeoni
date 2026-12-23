package com.kimkimkimjeonjeoni.domain.product.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductSearchCacheService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 상품 검색은 SecurityConfig 의 PUBLIC_GET_URLS 에 있어서 비로그인 사용자도 이용할 수 있다
@RestController
@RequiredArgsConstructor
@RequestMapping("/customer")
public class ProductSearchController {

	private final CustomerProductService customerProductService;
	private final ProductSearchCacheService productSearchCacheService;

	// v1: 캐시 없이 매번 DB 에서 검색한다. 정렬 기준은 상품 목록과 같고 기본은 최신순
	@GetMapping("/v1/products/search")
	public ResponseEntity<ApiResponse<PageResponse<CustomerProductResponse>>> findProductSearchList(
		@Valid
		@ModelAttribute
		ProductSearchRequest request,
		@PageableDefault(sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(customerProductService.findProductSearchList(request, pageable)));
	}

	// v2: 조건과 응답은 v1 과 같고, 같은 조건의 결과를 Redis 에 저장해 두고 다시 쓴다
	@GetMapping("/v2/products/search")
	public ResponseEntity<ApiResponse<PageResponse<CustomerProductResponse>>> findCachedProductSearchList(
		@Valid
		@ModelAttribute
		ProductSearchRequest request,
		@PageableDefault(sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(
			productSearchCacheService.findCachedProductSearchList(request, pageable)));
	}
}
