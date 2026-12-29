package com.kimkimkimjeonjeoni.domain.category.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;

// 아무것도 떠 있지 않은 포트로 연결해 Redis 가 꺼진 상황을 만든다
@SpringBootTest(classes = PopularCategoryService.class,
	properties = {"spring.data.redis.host=localhost", "spring.data.redis.port=1"})
@ImportAutoConfiguration(DataRedisAutoConfiguration.class)
class PopularCategoryRedisDownTest {

	@Autowired
	private PopularCategoryService popularCategoryService;

	@MockitoBean
	private CategoryRepository categoryRepository;

	@Test
	@DisplayName("Redis 에 연결할 수 없어도 상품 조회를 막지 않고, 인기 카테고리는 빈 목록을 반환한다")
	void redisDown_doesNotThrow() {
		assertThatCode(() -> popularCategoryService.createViewRecord(1L, "CUSTOMER:1"))
			.doesNotThrowAnyException();
		assertThat(popularCategoryService.findPopularCategoryList()).isEmpty();
	}
}
