package com.kimkimkimjeonjeoni.domain.product.service;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.common.config.CacheConfig;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;

import lombok.RequiredArgsConstructor;

// 캐시에 결과가 있으면 DB 커넥션을 쓰지 않도록 @Transactional 을 붙이지 않는다 (DB 조회는 v1 의 트랜잭션에서 한다)
@Service
@RequiredArgsConstructor
public class ProductSearchCacheService {

	private final CustomerProductService customerProductService;

	// 캐시에 있으면 그대로 반환하고, 없으면 v1 과 같은 방법으로 DB 에서 찾아 캐시에 저장한다
	@Cacheable(cacheNames = CacheConfig.PRODUCT_SEARCH, key = "#request.createCacheKey(#pageable)")
	public PageResponse<CustomerProductResponse> findCachedProductSearchList(ProductSearchRequest request,
		Pageable pageable) {
		return customerProductService.findProductSearchList(request, pageable);
	}
}
