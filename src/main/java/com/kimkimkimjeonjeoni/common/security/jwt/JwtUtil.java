package com.kimkimkimjeonjeoni.common.security.jwt;

import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.common.enums.UserRole;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

@Slf4j(topic = "JwtUtil")
@Component
public class JwtUtil {

	public static final String BEARER_PREFIX = "Bearer ";
	private static final String ROLE_CLAIM = "role";
	private static final String ADMIN_ROLE_CLAIM = "adminRole";
	private static final String TOKEN_TYPE_CLAIM = "type";
	public static final long REFRESH_TOKEN_TIME = 14 * 24 * 60 * 60 * 1000L; // 14일
	public static final long ADMIN_REFRESH_TOKEN_TIME = 1 * 24 * 60 * 60 * 1000L; // 하루

	public static final String ACCESS_TOKEN = "ACCESS";
	public static final String REFRESH_TOKEN = "REFRESH";

	@Value("${jwt.secret}")
	private String secretKey;
	private SecretKey key;

	// 설정이 없으면 고객, 셀러, 관리자 모두 10분 (로컬은 application-local.yml에서 길게 설정)
	// 필드 초기값은 Spring 없이 생성하는 단위 테스트에서 사용
	@Value("${jwt.access-token-time:10m}")
	private Duration accessTokenTime = Duration.ofMinutes(10);

	@Value("${jwt.admin-access-token-time:10m}")
	private Duration adminAccessTokenTime = Duration.ofMinutes(10);

	@PostConstruct
	public void init() {
		byte[] bytes = Base64.getDecoder().decode(secretKey);
		key = Keys.hmacShaKeyFor(bytes);
	}

	public String createAccessToken(Long userId, UserRole userRole) {
		return BEARER_PREFIX + createToken(userId, userRole, null, ACCESS_TOKEN, accessTokenTime.toMillis());
	}

	public String createAdminAccessToken(Long adminId, AdminRole adminRole) {
		return BEARER_PREFIX + createToken(adminId, UserRole.ADMIN, adminRole, ACCESS_TOKEN,
			adminAccessTokenTime.toMillis());
	}

	public String createRefreshToken(Long userId, UserRole userRole) {
		return createToken(userId, userRole, null, REFRESH_TOKEN, REFRESH_TOKEN_TIME);
	}

	public String createAdminRefreshToken(Long userId) {
		return createToken(userId, UserRole.ADMIN, null, REFRESH_TOKEN, ADMIN_REFRESH_TOKEN_TIME);
	}

	private String createToken(Long userId, UserRole userRole, AdminRole adminRole, String tokenType, long tokenTime) {
		Date date = new Date();

		return Jwts.builder()
			.id(UUID.randomUUID().toString()) // 같은 초에 발급해도 토큰이 겹치지 않도록 고유 ID 추가
			.subject(String.valueOf(userId))
			.claim(ROLE_CLAIM, userRole)
			.claim(ADMIN_ROLE_CLAIM, adminRole)
			.claim(TOKEN_TYPE_CLAIM, tokenType)
			.issuedAt(date)
			.expiration(new Date(date.getTime() + tokenTime))
			.signWith(key)
			.compact();
	}

	public Claims extractClaims(String token) {
		return Jwts.parser()
			.verifyWith(key)
			.build()
			.parseSignedClaims(token)
			.getPayload();
	}

	public boolean isAccessToken(Claims claims) {
		return ACCESS_TOKEN.equals(claims.get(TOKEN_TYPE_CLAIM, String.class));
	}

	public boolean isRefreshToken(Claims claims) {
		return REFRESH_TOKEN.equals(claims.get(TOKEN_TYPE_CLAIM, String.class));
	}

	// 관리자 토큰이 아니면 adminRole 클레임이 없으므로 null 반환
	public AdminRole extractAdminRole(Claims claims) {
		String adminRole = claims.get(ADMIN_ROLE_CLAIM, String.class);
		return adminRole == null ? null : AdminRole.valueOf(adminRole);
	}

	public Long extractUserId(Claims claims) {
		String userId = claims.getSubject();
		return Long.valueOf(userId);
	}

	public UserRole extractUserRole(Claims claims) {
		String userRole = claims.get(ROLE_CLAIM, String.class);
		return UserRole.valueOf(userRole);
	}

	// StompAuthInterceptor에서 사용 중이므로 유지
	public UserRole getUserRole(Claims claims) {
		return extractUserRole(claims);
	}

}
