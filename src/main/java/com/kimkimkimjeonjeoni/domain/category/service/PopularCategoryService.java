package com.kimkimkimjeonjeoni.domain.category.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.domain.category.dto.response.PopularCategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 하루(한국 시간) 단위로 카테고리별 상품을 본 사람 수를 Redis ZSet 에 모은다
// 인기 카테고리는 부가 기능이므로 Redis 에 문제가 생겨도 예외를 던지지 않고 로그만 남긴다
@Slf4j
@Service
@RequiredArgsConstructor
public class PopularCategoryService {

	private static final String RANKING_KEY = "popularCategory:ranking:%s";
	private static final String VIEWED_KEY = "popularCategory:viewed:%s:%s:%s";
	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
	private static final int MAX_RANK = 10;

	// 날짜가 바뀌면 새 키를 쓰므로, 지난 키는 하루가 지난 뒤 자동으로 지워지게 한다
	private static final Duration TTL = Duration.ofDays(1);

	private final StringRedisTemplate redisTemplate;
	private final CategoryRepository categoryRepository;

	// 같은 사람이 같은 카테고리의 상품을 하루에 여러 번 봐도 한 번만 센다
	public void createViewRecord(Long categoryId, String viewer) {
		LocalDate today = LocalDate.now(SEOUL);
		try {
			Boolean isFirstView = redisTemplate.opsForValue()
				.setIfAbsent(VIEWED_KEY.formatted(today, viewer, categoryId), "1", TTL);
			if (Boolean.TRUE.equals(isFirstView)) {
				String rankingKey = RANKING_KEY.formatted(today);
				redisTemplate.opsForZSet().incrementScore(rankingKey, String.valueOf(categoryId), 1);
				redisTemplate.expire(rankingKey, TTL);
			}
		} catch (DataAccessException ex) {
			log.warn("Failed to record category view: {}", ex.getMessage());
		}
	}

	// 오늘 상품을 본 사람이 많은 순서로 최대 10개를 반환한다
	public List<PopularCategoryResponse> findPopularCategoryList() {
		List<Long> rankedIds = findRankedIdList();
		if (rankedIds.isEmpty()) {
			return List.of();
		}
		// findAllById 는 순위 순서를 지켜 주지 않으므로, Map 에 담아 두고 순위대로 꺼낸다
		Map<Long, Category> categories = categoryRepository.findAllById(rankedIds).stream()
			.collect(Collectors.toMap(Category::getId, Function.identity()));
		return createResponseList(rankedIds, categories);
	}

	// 삭제된 카테고리를 빼도 10개를 채울 수 있게 오늘 순위를 모두 가져온다 (소분류 수만큼이라 많지 않다)
	private List<Long> findRankedIdList() {
		try {
			return redisTemplate.opsForZSet()
				.reverseRange(RANKING_KEY.formatted(LocalDate.now(SEOUL)), 0, -1)
				.stream()
				.map(Long::valueOf)
				.toList();
		} catch (DataAccessException ex) {
			log.warn("Failed to find popular categories: {}", ex.getMessage());
			return List.of();
		}
	}

	// 삭제된 카테고리는 건너뛰고, 남은 카테고리끼리 1위부터 순위를 매긴다
	private List<PopularCategoryResponse> createResponseList(List<Long> rankedIds, Map<Long, Category> categories) {
		List<PopularCategoryResponse> responses = new ArrayList<>();
		for (Long categoryId : rankedIds) {
			if (responses.size() == MAX_RANK) {
				break;
			}
			if (categories.containsKey(categoryId)) {
				responses.add(PopularCategoryResponse.of(responses.size() + 1, categories.get(categoryId)));
			}
		}
		return responses;
	}
}
