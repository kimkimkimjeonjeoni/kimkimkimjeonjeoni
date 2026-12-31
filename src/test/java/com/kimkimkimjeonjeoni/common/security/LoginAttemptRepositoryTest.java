package com.kimkimkimjeonjeoni.common.security;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;

@ExtendWith(MockitoExtension.class)
class LoginAttemptRepositoryTest {

	private static final LoginAttemptPolicy POLICY = LoginAttemptPolicy.ADMIN;
	// 대문자로 넣어도 키는 소문자여야 함
	private static final String LOGIN_ID = "Admin01";
	private static final String KEY = "login-attempt:ADMIN:admin01";

	@Mock
	private StringRedisTemplate redisTemplate;

	@Mock
	private ValueOperations<String, String> valueOperations;

	@InjectMocks
	private LoginAttemptRepository loginAttemptRepository;

	@Test
	@DisplayName("제한 횟수까지는 통과하고 만료 시간을 설정한다")
	void validateAttempt_withinLimit() {
		when(redisTemplate.opsForValue()).thenReturn(valueOperations);
		when(valueOperations.increment(KEY)).thenReturn((long)POLICY.getMaxAttempts());

		loginAttemptRepository.validateAttempt(POLICY, LOGIN_ID);

		verify(redisTemplate).expire(KEY, POLICY.getBlockTime());
	}

	@Test
	@DisplayName("제한을 넘으면 예외를 던지고 만료 시간을 늘리지 않는다")
	void validateAttempt_overLimit() {
		when(redisTemplate.opsForValue()).thenReturn(valueOperations);
		when(valueOperations.increment(KEY)).thenReturn(POLICY.getMaxAttempts() + 1L);

		assertThatThrownBy(() -> loginAttemptRepository.validateAttempt(POLICY, LOGIN_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(AuthErrorCode.TOO_MANY_LOGIN_ATTEMPTS);

		verify(redisTemplate, never()).expire(KEY, POLICY.getBlockTime());
	}

	@Test
	@DisplayName("remove는 해당 키를 삭제한다")
	void remove() {
		loginAttemptRepository.remove(POLICY, LOGIN_ID);

		verify(redisTemplate).delete(KEY);
	}
}
