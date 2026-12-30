package com.kimkimkimjeonjeoni.common.security;

import java.util.Locale;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class LoginAttemptRepository {

	private static final String KEY_PREFIX = "login-attempt:";

	private final StringRedisTemplate redisTemplate;

	// 시도 횟수를 먼저 올리고(동시 요청 대비), 제한을 넘었으면 예외
	public void validateAttempt(LoginAttemptPolicy policy, String loginId) {

		// 1. 키 생성
		String key = createKey(policy, loginId);

		// 2. 키 값 +1
		Long count = redisTemplate.opsForValue().increment(key);

		// 3. 기준 횟수 값 넘기면 error
		if (count > policy.getMaxAttempts()) {
			throw new BusinessException(AuthErrorCode.TOO_MANY_LOGIN_ATTEMPTS);
		}
		// 4. n 분뒤 key 자동 삭제
		redisTemplate.expire(key, policy.getBlockTime());
	}


	public void remove(LoginAttemptPolicy policy, String loginId) {
		redisTemplate.delete(createKey(policy, loginId));
	}

	// db는 대소문 구분 안할 수 있어 키는 소문자로 통일
	private String createKey(LoginAttemptPolicy policy, String loginId) {
		return KEY_PREFIX + policy.name() + ":" + loginId.toLowerCase(Locale.ROOT);
	}
}


