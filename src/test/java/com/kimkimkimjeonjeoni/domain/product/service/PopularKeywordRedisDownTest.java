package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

// 아무것도 떠 있지 않은 포트로 연결해 Redis 가 꺼진 상황을 만든다
@SpringBootTest(classes = PopularKeywordService.class,
	properties = {"spring.data.redis.host=localhost", "spring.data.redis.port=1"})
@ImportAutoConfiguration(DataRedisAutoConfiguration.class)
class PopularKeywordRedisDownTest {

	@Autowired
	private PopularKeywordService popularKeywordService;

	@Test
	@DisplayName("Redis 에 연결할 수 없어도 검색을 막지 않고, 인기 검색어는 빈 목록을 반환한다")
	void redisDown_doesNotThrow() {
		assertThatCode(() -> popularKeywordService.createSearchRecord("티셔츠", "CUSTOMER:1"))
			.doesNotThrowAnyException();
		assertThat(popularKeywordService.findPopularKeywordList()).isEmpty();
	}
}
