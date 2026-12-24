package com.kimkimkimjeonjeoni.common.security.jwt;

import java.time.Instant;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.enums.UserRole;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * 단위 테스트용 토큰 발급 유틸리티 클래스
 *
 * <p> 단위 테스트 시,필요한 여러 상황의 토큰을 제공
 * <br> 액세스 토큰, 리프레시 토큰, 만료된 토큰, 위조된 토큰
 */
public class JwtFixture {

	// 테스트용 가짜 비밀키
	private static final String SECRET_KEY = "bqVCn40IuFIgCc35kbBMiz+iJBRsNPfb6tKkE1TNGsM=";
	private static final SecretKey KEY = Keys.hmacShaKeyFor(Base64.getDecoder().decode(SECRET_KEY));
	public static final JwtUtil JWT_UTIL = createJwtUtil();

	public static String accessToken(Long id, UserRole role) {
		return JWT_UTIL.createAccessToken(id, role);
	}

	public static String refreshToken(Long id, UserRole role) {
		return JWT_UTIL.createRefreshToken(id, role);
	}

	// 만료 토큰 생성 팩토리
	public static String expiredToken() {
		return JwtUtil.BEARER_PREFIX + Jwts.builder()
			.subject("1")
			.expiration(Date.from(Instant.now().minusSeconds(60)))
			.signWith(KEY)
			.compact();
	}

	// 위조 토큰 생성 팩토리
	public static String forgedToken() {
		return JwtUtil.BEARER_PREFIX + Jwts.builder()
			.subject("1")
			.expiration(java.util.Date.from(Instant.now().plusSeconds(60)))
			.signWith(Jwts.SIG.HS256.key().build()) // 무작위 SecretKey 생성
			.compact();
	}

	// 테스트용 가짜 비밀키를 사용하는 JwtUtil 생성
	private static JwtUtil createJwtUtil() {
		JwtUtil jwtUtil = new JwtUtil();
		ReflectionTestUtils.setField(jwtUtil, "secretKey", SECRET_KEY);
		jwtUtil.init(); // JwtUtil의 초기화 메서드로 가짜 비밀키 기반 SecretKey 생성
		return jwtUtil;
	}
}
