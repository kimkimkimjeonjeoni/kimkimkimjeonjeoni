package com.kimkimkimjeonjeoni.common.security.jwt;

import java.time.Duration;
import java.util.Optional;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.common.enums.UserRole;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class RefreshTokenRepository {

	private static final String KEY_PREFIX = "refresh:";

	private final StringRedisTemplate redisTemplate;

	// 저장
	public void save(UserRole userRole, Long userId, String refreshToken) {

		long refreshTokenTime = userRole == UserRole.ADMIN
			? JwtUtil.ADMIN_REFRESH_TOKEN_TIME
			: JwtUtil.REFRESH_TOKEN_TIME;
		redisTemplate.opsForValue()
			.set(createKey(userRole, userId), refreshToken,
				Duration.ofMillis(refreshTokenTime));
	}

	// 조회
	public Optional<String> find(UserRole userRole, Long userId) {
		return Optional.ofNullable(redisTemplate.opsForValue().get(createKey(userRole, userId)));
	}

	// 삭제
	public void remove(UserRole userRole, Long userId) {
		redisTemplate.delete(createKey(userRole, userId));

	}

	private String createKey(UserRole userRole, Long userId) {
		return KEY_PREFIX + userRole.name() + ":" + userId;
	}

}
