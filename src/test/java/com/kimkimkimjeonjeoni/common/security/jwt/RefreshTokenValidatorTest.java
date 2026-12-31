package com.kimkimkimjeonjeoni.common.security.jwt;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;

@ExtendWith(MockitoExtension.class)
class RefreshTokenValidatorTest {

	@Mock
	private JwtUtil jwtUtil;

	@Mock
	private RefreshTokenRepository refreshTokenRepository;

	@InjectMocks
	private RefreshTokenValidator refreshTokenValidator;

	@Test
	@DisplayName("저장된 토큰과 다르면 예외를 던지고 저장된 토큰을 삭제한다")
	void validateStoredToken_mismatch_removesSession() {
		when(refreshTokenRepository.find(UserRole.ADMIN, 1L)).thenReturn(Optional.of("new-token"));

		assertThatThrownBy(() -> refreshTokenValidator.validateStoredToken("old-token", UserRole.ADMIN, 1L))
			.isInstanceOf(BusinessException.class);

		verify(refreshTokenRepository).remove(UserRole.ADMIN, 1L);
	}

	@Test
	@DisplayName("저장된 토큰과 같으면 삭제하지 않는다")
	void validateStoredToken_match_keepsSession() {
		when(refreshTokenRepository.find(UserRole.ADMIN, 1L)).thenReturn(Optional.of("token"));

		refreshTokenValidator.validateStoredToken("token", UserRole.ADMIN, 1L);

		verify(refreshTokenRepository, never()).remove(UserRole.ADMIN, 1L);
	}
}
