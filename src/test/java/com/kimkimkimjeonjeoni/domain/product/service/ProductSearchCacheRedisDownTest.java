package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.kimkimkimjeonjeoni.common.config.CacheConfig;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;

// 아무것도 떠 있지 않은 포트로 연결해 Redis 가 꺼진 상황을 만든다
@SpringBootTest(classes = {CacheConfig.class, ProductSearchCacheService.class},
	properties = {"spring.data.redis.host=localhost", "spring.data.redis.port=1"})
@ImportAutoConfiguration(DataRedisAutoConfiguration.class)
class ProductSearchCacheRedisDownTest {

	@Autowired
	private ProductSearchCacheService productSearchCacheService;

	@MockitoBean
	private CustomerProductService customerProductService;

	@Test
	@DisplayName("Redis 에 연결할 수 없어도 DB 에서 찾은 결과를 반환한다")
	void findCachedProductSearchList_redisDown_fallsBackToDb() {
		Pageable pageable = PageRequest.of(0, 10);
		ProductSearchRequest request = new ProductSearchRequest();
		request.setKeyword("티셔츠");
		Page<CustomerProductResponse> empty = new PageImpl<>(List.of(), pageable, 0);
		PageResponse<CustomerProductResponse> expected = PageResponse.from(empty);
		given(customerProductService.findProductSearchList(request, pageable)).willReturn(expected);

		assertThat(productSearchCacheService.findCachedProductSearchList(request, pageable)).isSameAs(expected);
	}
}
