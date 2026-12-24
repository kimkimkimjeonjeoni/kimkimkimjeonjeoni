package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.github.benmanes.caffeine.cache.Policy;
import com.kimkimkimjeonjeoni.common.config.CacheConfig;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;

// 로컬 캐시만 쓰므로 Redis 와 MySQL 이 없어도 실행할 수 있다
@SpringBootTest(classes = {CacheConfig.class, ProductSearchCacheService.class},
	properties = "spring.cache.type=caffeine")
class ProductSearchLocalCacheTest {

	private static final Pageable FIRST_PAGE = PageRequest.of(0, 10);

	@Autowired
	private ProductSearchCacheService productSearchCacheService;

	@Autowired
	private CacheManager cacheManager;

	@MockitoBean
	private CustomerProductService customerProductService;

	@BeforeEach
	void setUp() {
		cacheManager.getCache(CacheConfig.PRODUCT_SEARCH).clear();
		given(customerProductService.findProductSearchList(any(), any())).willAnswer(invocation -> page());
		clearInvocations(customerProductService);
	}

	@Test
	@DisplayName("같은 조건으로 다시 검색하면 DB 를 조회하지 않고 메모리에 저장한 결과를 반환한다")
	void findCachedProductSearchList_sameCondition_usesLocalCache() {
		PageResponse<CustomerProductResponse> first = search("티셔츠", FIRST_PAGE);
		PageResponse<CustomerProductResponse> second = search(" 티셔츠 ", FIRST_PAGE);

		assertThat(second).isSameAs(first);
		then(customerProductService).should(times(1)).findProductSearchList(any(), any());
	}

	@Test
	@DisplayName("검색어나 페이지가 다르면 캐시를 함께 쓰지 않는다")
	void findCachedProductSearchList_differentCondition_doesNotShareCache() {
		search("티셔츠", FIRST_PAGE);
		search("바지", FIRST_PAGE);
		search("티셔츠", PageRequest.of(1, 10));

		then(customerProductService).should(times(3)).findProductSearchList(any(), any());
	}

	@Test
	@DisplayName("로컬 캐시는 1분 뒤에 만료되고 최대 1,000개까지만 저장한다")
	void localCache_hasTtlAndMaximumSize() {
		CaffeineCache cache = (CaffeineCache)cacheManager.getCache(CacheConfig.PRODUCT_SEARCH);
		Policy<Object, Object> policy = cache.getNativeCache().policy();

		assertThat(policy.expireAfterWrite().orElseThrow().getExpiresAfter()).isEqualTo(Duration.ofMinutes(1));
		assertThat(policy.eviction().orElseThrow().getMaximum()).isEqualTo(1_000);
	}

	private PageResponse<CustomerProductResponse> search(String keyword, Pageable pageable) {
		ProductSearchRequest request = new ProductSearchRequest();
		request.setKeyword(keyword);
		return productSearchCacheService.findCachedProductSearchList(request, pageable);
	}

	private PageResponse<CustomerProductResponse> page() {
		Product product = Product.create(1L, 10L, 2L, "반소매 티셔츠", 10_000L, "설명", 5, "thumb.png");
		return PageResponse.from(new PageImpl<>(List.of(product), FIRST_PAGE, 1), CustomerProductResponse::from);
	}
}
