package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.awaitility.Awaitility.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.kimkimkimjeonjeoni.common.config.CacheConfig;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;

// 실제 Redis 가 필요하다: docker compose up -d redis 후 실행 (MySQL 은 필요 없다)
@SpringBootTest(classes = {CacheConfig.class, ProductSearchCacheService.class})
@ImportAutoConfiguration(DataRedisAutoConfiguration.class)
class ProductSearchCacheServiceTest {

	private static final Pageable FIRST_PAGE = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id"));

	// 다른 캐시와 겹치지 않도록 테스트마다 다른 검색어를 쓴다
	private final String keyword = "캐시테스트" + UUID.randomUUID();

	@Autowired
	private ProductSearchCacheService productSearchCacheService;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@MockitoBean
	private CustomerProductService customerProductService;

	@AfterEach
	void tearDown() {
		redisTemplate.delete(findCacheKeys());
	}

	@Test
	@DisplayName("같은 조건으로 다시 검색하면 DB 를 조회하지 않고 처음과 같은 결과를 반환한다")
	void findCachedProductSearchList_sameCondition_usesCache() {
		given(customerProductService.findProductSearchList(any(), any())).willReturn(page());

		PageResponse<CustomerProductResponse> first = search(request(keyword), FIRST_PAGE);
		awaitCached();
		PageResponse<CustomerProductResponse> second = search(request("  " + keyword + " "), FIRST_PAGE);

		then(customerProductService).should(times(1)).findProductSearchList(any(), any());
		assertThat(second).isNotSameAs(first).usingRecursiveComparison().isEqualTo(first);
		assertThat(second.getContent()).hasSize(1);
	}

	@Test
	@DisplayName("검색 조건·페이지·정렬 중 하나라도 다르면 캐시를 함께 쓰지 않는다")
	void findCachedProductSearchList_differentCondition_doesNotShareCache() {
		given(customerProductService.findProductSearchList(any(), any())).willReturn(page());
		ProductSearchRequest category = request(keyword);
		category.setCategoryId(1L);
		ProductSearchRequest brand = request(keyword);
		brand.setBrandId(1L);
		ProductSearchRequest minPrice = request(keyword);
		minPrice.setMinPrice(1L);
		ProductSearchRequest maxPrice = request(keyword);
		maxPrice.setMaxPrice(1L);

		for (ProductSearchRequest request : List.of(request(keyword), category, brand, minPrice, maxPrice,
			request(keyword + "2"))) {
			search(request, FIRST_PAGE);
		}
		search(request(keyword), PageRequest.of(1, 10, FIRST_PAGE.getSort()));
		search(request(keyword), PageRequest.of(0, 20, FIRST_PAGE.getSort()));
		search(request(keyword), PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "id")));
		search(request(keyword), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "price")));

		then(customerProductService).should(times(10)).findProductSearchList(any(), any());
	}

	@Test
	@DisplayName("검색 결과는 최대 1분 동안만 저장된다")
	void findCachedProductSearchList_expiresWithinOneMinute() {
		given(customerProductService.findProductSearchList(any(), any())).willReturn(page());

		search(request(keyword), FIRST_PAGE);
		awaitCached();

		assertThat(findCacheKeys()).hasSize(1)
			.allSatisfy(key -> assertThat(redisTemplate.getExpire(key)).isBetween(1L, 60L));
	}

	@Test
	@DisplayName("검색 중 예외가 나면 저장하지 않고 그대로 던진다")
	void findCachedProductSearchList_exception_isNotCached() {
		given(customerProductService.findProductSearchList(any(), any()))
			.willThrow(new BusinessException(ProductErrorCode.PRODUCT_INVALID_SORT));

		assertThatThrownBy(() -> search(request(keyword), FIRST_PAGE)).isInstanceOf(BusinessException.class);

		assertThat(findCacheKeys()).isEmpty();
	}

	private PageResponse<CustomerProductResponse> search(ProductSearchRequest request, Pageable pageable) {
		return productSearchCacheService.findCachedProductSearchList(request, pageable);
	}

	// 캐시는 비동기로 저장되므로, 저장될 때까지 기다린 뒤에 확인한다
	private void awaitCached() {
		await().atMost(Duration.ofSeconds(5)).until(() -> !findCacheKeys().isEmpty());
	}

	private Set<String> findCacheKeys() {
		return redisTemplate.keys(CacheConfig.PRODUCT_SEARCH + "::*" + keyword + "*");
	}

	private ProductSearchRequest request(String keyword) {
		ProductSearchRequest request = new ProductSearchRequest();
		request.setKeyword(keyword);
		return request;
	}

	private PageResponse<CustomerProductResponse> page() {
		Product product = Product.create(1L, 10L, 2L, "반소매 티셔츠", 3_000_000_000L, "설명", 0, "thumb.png");
		return PageResponse.from(new PageImpl<>(List.of(product), FIRST_PAGE, 11), CustomerProductResponse::from);
	}
}
