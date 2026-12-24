package com.kimkimkimjeonjeoni.domain.product.controller;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.response.PopularKeywordResponse;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.product.service.PopularKeywordService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductSearchCacheService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 상품 검색은 SecurityConfig 의 PUBLIC_GET_URLS 에 있어서 비로그인 사용자도 이용할 수 있다
@RestController
@RequiredArgsConstructor
@RequestMapping("/customer")
public class ProductSearchController {

	private final CustomerProductService customerProductService;
	private final ProductSearchCacheService productSearchCacheService;
	private final PopularKeywordService popularKeywordService;

	// v1: 캐시 없이 매번 DB 에서 검색한다. 정렬 기준은 상품 목록과 같고 기본은 최신순
	@GetMapping("/v1/products/search")
	public ResponseEntity<ApiResponse<PageResponse<CustomerProductResponse>>> findProductSearchList(
		@Valid
		@ModelAttribute
		ProductSearchRequest request,
		@PageableDefault(sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable,
		@AuthenticationPrincipal
		AuthUser authUser,
		HttpServletRequest httpRequest) {
		PageResponse<CustomerProductResponse> response = customerProductService.findProductSearchList(request,
			pageable);
		createSearchRecord(request, response, authUser, httpRequest);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// v2: 조건과 응답은 v1 과 같고, 같은 조건의 결과를 Redis 에 저장해 두고 다시 쓴다
	@GetMapping("/v2/products/search")
	public ResponseEntity<ApiResponse<PageResponse<CustomerProductResponse>>> findCachedProductSearchList(
		@Valid
		@ModelAttribute
		ProductSearchRequest request,
		@PageableDefault(sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable,
		@AuthenticationPrincipal
		AuthUser authUser,
		HttpServletRequest httpRequest) {
		PageResponse<CustomerProductResponse> response = productSearchCacheService.findCachedProductSearchList(
			request, pageable);
		createSearchRecord(request, response, authUser, httpRequest);
		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 오늘 많이 검색된 검색어를 순위대로 최대 10개 반환한다
	@GetMapping("/search/popular-keywords")
	public ResponseEntity<ApiResponse<List<PopularKeywordResponse>>> findPopularKeywordList() {
		return ResponseEntity.ok(ApiResponse.ok(popularKeywordService.findPopularKeywordList()));
	}

	// v2 는 캐시에 있으면 서비스 메서드가 실행되지 않으므로, v1 과 v2 모두 여기서 센다
	// 오타처럼 결과가 없는 검색어는 인기 검색어에 올리지 않는다
	private void createSearchRecord(ProductSearchRequest request, PageResponse<CustomerProductResponse> response,
		AuthUser authUser, HttpServletRequest httpRequest) {
		if (response.getTotalElements() > 0) {
			popularKeywordService.createSearchRecord(request.getKeyword(), createSearcher(authUser, httpRequest));
		}
	}

	// 로그인한 사용자는 역할과 id 로, 비로그인 사용자는 IP 로 구분한다 (id 는 역할마다 따로 매겨져 겹칠 수 있다)
	private String createSearcher(AuthUser authUser, HttpServletRequest httpRequest) {
		if (authUser == null) {
			return "GUEST:" + httpRequest.getRemoteAddr();
		}
		return authUser.getUserRole() + ":" + authUser.getId();
	}
}
