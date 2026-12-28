package com.kimkimkimjeonjeoni.domain.product.service;

import static org.assertj.core.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.kimkimkimjeonjeoni.domain.product.dto.response.PopularKeywordResponse;

// 실제 Redis 가 필요하다: docker compose up -d redis 후 실행 (MySQL 은 필요 없다)
// 로컬에서 쌓인 인기 검색어와 섞이지 않도록 앱이 쓰지 않는 15번 DB 를 쓴다
@SpringBootTest(classes = PopularKeywordService.class, properties = "spring.data.redis.database=15")
@ImportAutoConfiguration(DataRedisAutoConfiguration.class)
class PopularKeywordServiceTest {

	private static final int THREAD_COUNT = 30;

	@Autowired
	private PopularKeywordService popularKeywordService;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@BeforeEach
	@AfterEach
	void clear() {
		redisTemplate.delete(redisTemplate.keys("popularKeyword:*"));
	}

	@Test
	@DisplayName("검색한 사람이 많은 순서로 순위를 매긴다")
	void findPopularKeywordList_ordersBySearcherCount() {
		search("바지", 2);
		search("티셔츠", 3);
		search("모자", 1);

		assertThat(popularKeywordService.findPopularKeywordList())
			.extracting(PopularKeywordResponse::getRank, PopularKeywordResponse::getKeyword)
			.containsExactly(tuple(1, "티셔츠"), tuple(2, "바지"), tuple(3, "모자"));
	}

	@Test
	@DisplayName("검색어가 많아도 10개까지만 반환한다")
	void findPopularKeywordList_returnsTopTen() {
		for (int i = 1; i <= 12; i++) {
			search("검색어" + i, i);
		}

		assertThat(popularKeywordService.findPopularKeywordList()).hasSize(10)
			.extracting(PopularKeywordResponse::getKeyword)
			.startsWith("검색어12").endsWith("검색어3");
	}

	@Test
	@DisplayName("오늘 검색 기록이 없으면 빈 목록을 반환한다")
	void findPopularKeywordList_noRecord_returnsEmpty() {
		assertThat(popularKeywordService.findPopularKeywordList()).isEmpty();
	}

	@Test
	@DisplayName("같은 사람이 대소문자나 공백만 바꿔 다시 검색해도 한 번만 센다")
	void createSearchRecord_sameSearcher_countsOnce() {
		popularKeywordService.createSearchRecord("Nike Air", "CUSTOMER:1");
		popularKeywordService.createSearchRecord("  nike   air ", "CUSTOMER:1");

		assertThat(findCount("nike air")).isEqualTo(1);
	}

	@Test
	@DisplayName("같은 사람이 동시에 여러 번 검색해도 한 번만 센다")
	void createSearchRecord_sameSearcherConcurrently_countsOnce() throws Exception {
		searchConcurrently(i -> "CUSTOMER:1");

		assertThat(findCount("티셔츠")).isEqualTo(1);
	}

	@Test
	@DisplayName("여러 사람이 동시에 검색하면 빠짐없이 센다")
	void createSearchRecord_differentSearchersConcurrently_countsAll() throws Exception {
		searchConcurrently(i -> "CUSTOMER:" + i);

		assertThat(findCount("티셔츠")).isEqualTo(THREAD_COUNT);
	}

	@Test
	@DisplayName("저장한 값은 모두 하루 안에 지워진다")
	void createSearchRecord_expiresWithinOneDay() {
		search("티셔츠", 1);

		Set<String> keys = redisTemplate.keys("popularKeyword:*");
		assertThat(keys).hasSize(2)
			.allSatisfy(key -> assertThat(redisTemplate.getExpire(key)).isBetween(1L, 86_400L));
	}

	private void search(String keyword, int searcherCount) {
		for (int i = 0; i < searcherCount; i++) {
			popularKeywordService.createSearchRecord(keyword, "CUSTOMER:" + i);
		}
	}

	private void searchConcurrently(IntFunction<String> searcher) throws Exception {
		CyclicBarrier barrier = new CyclicBarrier(THREAD_COUNT);
		ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
		try {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < THREAD_COUNT; i++) {
				String name = searcher.apply(i);
				futures.add(executor.submit(() -> {
					barrier.await(10, TimeUnit.SECONDS);
					popularKeywordService.createSearchRecord("티셔츠", name);
					return null;
				}));
			}
			for (Future<?> future : futures) {
				future.get(20, TimeUnit.SECONDS);
			}
		} finally {
			executor.shutdownNow();
		}
	}

	private Double findCount(String keyword) {
		String rankingKey = redisTemplate.keys("popularKeyword:ranking:*").iterator().next();
		return redisTemplate.opsForZSet().score(rankingKey, keyword);
	}
}
