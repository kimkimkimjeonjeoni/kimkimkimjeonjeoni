package com.kimkimkimjeonjeoni.common.security.jwt;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RefreshTokenValidator {

	private final JwtUtil jwtUtil;
	private final RefreshTokenRepository refreshTokenRepository;

	// 토큰 자체를 검증하고 userId 반환
	public Long validateToken(String token, UserRole userRole) {
		Claims claims;
		try {
			claims = jwtUtil.extractClaims(token);
		} catch (ExpiredJwtException e) {
			throw new BusinessException(AuthErrorCode.EXPIRED_TOKEN);
		} catch (JwtException | IllegalArgumentException e) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		if (!jwtUtil.isRefreshToken(claims) || jwtUtil.extractUserRole(claims) != userRole) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}
		return jwtUtil.extractUserId(claims);
	}

	// Redis에 저장된 토큰과 같은지 검증
	public void validateStoredToken(String token, UserRole userRole, Long userId) {
		String storedToken = refreshTokenRepository.find(userRole, userId)
			.orElseThrow(() -> new BusinessException(AuthErrorCode.INVALID_TOKEN));

		if (!storedToken.equals(token)) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}
	}
}
