package com.kimkimkimjeonjeoni.domain.product.service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.domain.product.dto.response.PopularKeywordResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 하루(한국 시간) 단위로 검색어별 검색한 사람 수를 Redis ZSet 에 모은다
// 인기 검색어는 부가 기능이므로 Redis 에 문제가 생겨도 예외를 던지지 않고 로그만 남긴다
@Slf4j
@Service
@RequiredArgsConstructor
public class PopularKeywordService {

	private static final String RANKING_KEY = "popularKeyword:ranking:%s";
	private static final String SEARCHED_KEY = "popularKeyword:searched:%s:%s:%s";
	private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
	private static final int MAX_RANK = 10;

	// 날짜가 바뀌면 새 키를 쓰므로, 지난 키는 하루가 지난 뒤 자동으로 지워지게 한다
	private static final Duration TTL = Duration.ofDays(1);

	private final StringRedisTemplate redisTemplate;

	// 같은 사람이 같은 검색어를 하루에 여러 번 검색해도 한 번만 센다
	public void createSearchRecord(String keyword, String searcher) {
		String normalizedKeyword = normalize(keyword);
		LocalDate today = LocalDate.now(SEOUL);
		try {
			// 확인과 저장을 한 번에 하는 SET NX 라서 동시에 요청해도 한 요청만 true 를 받는다
			Boolean isFirstSearch = redisTemplate.opsForValue()
				.setIfAbsent(SEARCHED_KEY.formatted(today, searcher, normalizedKeyword), "1", TTL);
			if (Boolean.TRUE.equals(isFirstSearch)) {
				String rankingKey = RANKING_KEY.formatted(today);
				redisTemplate.opsForZSet().incrementScore(rankingKey, normalizedKeyword, 1);
				redisTemplate.expire(rankingKey, TTL);
			}
		} catch (DataAccessException ex) {
			log.warn("Failed to record search keyword: {}", ex.getMessage());
		}
	}

	// 오늘 많이 검색된 순서로 최대 10개를 반환한다
	public List<PopularKeywordResponse> findPopularKeywordList() {
		try {
			Set<String> keywords = redisTemplate.opsForZSet()
				.reverseRange(RANKING_KEY.formatted(LocalDate.now(SEOUL)), 0, MAX_RANK - 1);
			return createResponseList(keywords);
		} catch (DataAccessException ex) {
			log.warn("Failed to find popular keywords: {}", ex.getMessage());
			return List.of();
		}
	}

	private List<PopularKeywordResponse> createResponseList(Set<String> keywords) {
		List<PopularKeywordResponse> responses = new ArrayList<>();
		for (String keyword : keywords) {
			responses.add(PopularKeywordResponse.of(responses.size() + 1, keyword));
		}
		return responses;
	}

	// "Nike", " nike " 처럼 대소문자와 공백만 다른 검색어는 같은 검색어로 센다
	private String normalize(String keyword) {
		return keyword.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}
}
