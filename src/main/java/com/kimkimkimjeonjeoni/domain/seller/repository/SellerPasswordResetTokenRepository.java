package com.kimkimkimjeonjeoni.domain.seller.repository;

import java.time.Duration;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

// 비밀번호 재설정 토큰: Redis에 "seller:reset-token:{토큰}" = sellerId 로 저장하고, TTL이 지나면 Redis가 지운다
@Repository
@RequiredArgsConstructor
public class SellerPasswordResetTokenRepository {

	public static final Duration TOKEN_TTL = Duration.ofMinutes(10);
	private static final String KEY_PREFIX = "seller:reset-token:";

	private final StringRedisTemplate redisTemplate;

	// 저장
	public void save(String resetToken, Long sellerId) {
		redisTemplate.opsForValue().set(createKey(resetToken), String.valueOf(sellerId), TOKEN_TTL);
	}

	// 조회
	public Optional<Long> findSellerId(String resetToken) {
		return Optional.ofNullable(redisTemplate.opsForValue().get(createKey(resetToken))).map(Long::valueOf);
	}

	// 조회와 삭제를 한 번에 (GETDEL): 같은 토큰으로 동시에 두 번 요청해도 한 번만 성공한다
	public Optional<Long> consume(String resetToken) {
		return Optional.ofNullable(redisTemplate.opsForValue().getAndDelete(createKey(resetToken))).map(Long::valueOf);
	}

	// 삭제
	public void remove(String resetToken) {
		redisTemplate.delete(createKey(resetToken));
	}

	private String createKey(String resetToken) {
		return KEY_PREFIX + resetToken;
	}
}
