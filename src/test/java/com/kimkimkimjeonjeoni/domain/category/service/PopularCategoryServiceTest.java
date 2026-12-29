package com.kimkimkimjeonjeoni.domain.category.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.LongStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.domain.category.dto.response.PopularCategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;

// 실제 Redis 가 필요하다: docker compose up -d redis 후 실행 (MySQL 은 필요 없다)
// 로컬에서 쌓인 인기 카테고리와 섞이지 않도록 앱이 쓰지 않는 15번 DB 를 쓴다
@SpringBootTest(classes = PopularCategoryService.class, properties = "spring.data.redis.database=15")
@ImportAutoConfiguration(DataRedisAutoConfiguration.class)
class PopularCategoryServiceTest {

	private static final int THREAD_COUNT = 30;

	@Autowired
	private PopularCategoryService popularCategoryService;

	@Autowired
	private StringRedisTemplate redisTemplate;

	@MockitoBean
	private CategoryRepository categoryRepository;

	@BeforeEach
	@AfterEach
	void clear() {
		redisTemplate.delete(redisTemplate.keys("popularCategory:*"));
	}

	@Test
	@DisplayName("DB 가 다른 순서로 돌려줘도 본 사람이 많은 순서로 순위를 매긴다")
	void findPopularCategoryList_ordersByViewerCount() {
		view(1L, 2);
		view(2L, 3);
		view(3L, 1);
		givenCategories(1L, 2L, 3L);

		assertThat(popularCategoryService.findPopularCategoryList())
			.extracting(PopularCategoryResponse::getRank, PopularCategoryResponse::getCategoryId,
				PopularCategoryResponse::getName)
			.containsExactly(tuple(1, 2L, "카테고리2"), tuple(2, 1L, "카테고리1"), tuple(3, 3L, "카테고리3"));
	}

	@Test
	@DisplayName("삭제된 카테고리는 빼고 순위를 다시 매긴다")
	void findPopularCategoryList_skipsDeletedCategory() {
		view(1L, 3);
		view(2L, 2);
		view(3L, 1);
		givenCategories(1L, 3L);

		assertThat(popularCategoryService.findPopularCategoryList())
			.extracting(PopularCategoryResponse::getRank, PopularCategoryResponse::getCategoryId)
			.containsExactly(tuple(1, 1L), tuple(2, 3L));
	}

	@Test
	@DisplayName("1위 카테고리가 삭제돼도 남은 카테고리로 10개를 채운다")
	void findPopularCategoryList_returnsTopTen() {
		for (int i = 1; i <= 12; i++) {
			view((long)i, i);
		}
		givenCategories(LongStream.rangeClosed(1, 11).boxed().toArray(Long[]::new));

		assertThat(popularCategoryService.findPopularCategoryList()).hasSize(10)
			.extracting(PopularCategoryResponse::getCategoryId)
			.startsWith(11L).endsWith(2L);
	}

	@Test
	@DisplayName("오늘 조회 기록이 없으면 DB 를 조회하지 않고 빈 목록을 반환한다")
	void findPopularCategoryList_noRecord_returnsEmpty() {
		assertThat(popularCategoryService.findPopularCategoryList()).isEmpty();
		then(categoryRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("같은 사람이 같은 카테고리를 여러 번 봐도 한 번만 센다")
	void createViewRecord_sameViewer_countsOnce() {
		popularCategoryService.createViewRecord(1L, "CUSTOMER:1");
		popularCategoryService.createViewRecord(1L, "CUSTOMER:1");
		popularCategoryService.createViewRecord(1L, "GUEST:127.0.0.1");

		String rankingKey = redisTemplate.keys("popularCategory:ranking:*").iterator().next();
		assertThat(redisTemplate.opsForZSet().score(rankingKey, "1")).isEqualTo(2);
	}

	@Test
	@DisplayName("같은 사람이 같은 카테고리를 동시에 여러 번 봐도 한 번만 센다")
	void createViewRecord_sameViewerConcurrently_countsOnce() throws Exception {
		CyclicBarrier barrier = new CyclicBarrier(THREAD_COUNT);
		ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
		try {
			List<Future<?>> futures = new ArrayList<>();
			for (int i = 0; i < THREAD_COUNT; i++) {
				futures.add(executor.submit(() -> {
					barrier.await(10, TimeUnit.SECONDS);
					popularCategoryService.createViewRecord(1L, "CUSTOMER:1");
					return null;
				}));
			}
			for (Future<?> future : futures) {
				future.get(20, TimeUnit.SECONDS);
			}
		} finally {
			executor.shutdownNow();
		}

		String rankingKey = redisTemplate.keys("popularCategory:ranking:*").iterator().next();
		assertThat(redisTemplate.opsForZSet().score(rankingKey, "1")).isEqualTo(1);
	}

	@Test
	@DisplayName("저장한 값은 모두 하루 안에 지워진다")
	void createViewRecord_expiresWithinOneDay() {
		view(1L, 1);

		Set<String> keys = redisTemplate.keys("popularCategory:*");
		assertThat(keys).hasSize(2)
			.allSatisfy(key -> assertThat(redisTemplate.getExpire(key)).isBetween(1L, 86_400L));
	}

	private void view(Long categoryId, int viewerCount) {
		for (int i = 0; i < viewerCount; i++) {
			popularCategoryService.createViewRecord(categoryId, "CUSTOMER:" + i);
		}
	}

	// DB 에 남아 있는 카테고리를 id 순서로 돌려준다
	private void givenCategories(Long... ids) {
		List<Category> categories = Arrays.stream(ids).map(this::createCategory).toList();
		given(categoryRepository.findAllById(any())).willReturn(categories);
	}

	private Category createCategory(Long id) {
		Category category = Category.create("카테고리" + id, null, 0);
		ReflectionTestUtils.setField(category, "id", id);
		return category;
	}
}
