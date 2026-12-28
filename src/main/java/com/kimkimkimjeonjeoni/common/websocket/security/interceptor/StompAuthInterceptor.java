package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import static org.springframework.messaging.simp.stomp.StompCommand.*;

import java.time.Duration;
import java.time.Instant;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.WebSocketErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.websocket.WebSocketSessionManager;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketUserType;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;

/**
 * STOMP 인증 인터셉터 (2)
 *
 * <p> CONNECT, STOMP일 경우, 인증을 수행하여 인증 객체를 웹 소켓 세션에 저장
 * <br> - 인증 실패할 경우 세션 닫음
 *
 * <p> CONNECT, STOMP, DISCONNECT 외의 모든 요청에 인증 객체가 존재하는지 확인
 * <br> - 인증 정보 없을 경우 세션 닫음
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

	private final JwtUtil jwtUtil;
	private final WebSocketSessionManager sessionManager;

	// 연결 끊기 전 에러 프레임을 내보내기 위한 딜레이
	private static final Duration AUTH_FAILURE_CLOSE_DELAY = Duration.ofSeconds(3);

	@Override
	public @Nullable Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

		// NPE 방지 (현재 구조에선 없음) || heartbeat일 경우
		if (accessor == null || accessor.isHeartbeat()) {
			return message;
		}

		// 종료 요청은 인증 없이 허용 (어차피 종료라 막을 이유 X)
		if (accessor.getCommand() == DISCONNECT) {
			return message;
		}

		if (accessor.getCommand() == CONNECT || accessor.getCommand() == STOMP) {
			try {
				authenticate(accessor);
			} catch (Exception e) {
				closeAfterAuthFailure(accessor); // 인증 실패시 연결 제거
				throw e;
			}
			return message;
		}

		// 나머지 요청들에 대해 인증 정보 확인
		if (accessor.getUser() == null) {
			closeAfterAuthFailure(accessor); // 인증 정보 없을 경우 연결 제거
			throw new BusinessException(AuthErrorCode.UNAUTHORIZED);
		}

		return message;
	}

	private void authenticate(StompHeaderAccessor accessor) {
		// HttpHeaders가 HTTP 관련이긴 하지만 STOMP도 인증 헤더 이름 동일 설정 -> 일단 사용
		String header = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);

		if (header == null || !header.startsWith(JwtUtil.BEARER_PREFIX)) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		Claims claims;
		try {
			claims = jwtUtil.extractClaims(header.substring(JwtUtil.BEARER_PREFIX.length()));
		} catch (ExpiredJwtException e) {
			throw new BusinessException(AuthErrorCode.EXPIRED_TOKEN);
		} catch (JwtException | IllegalArgumentException e) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		if (!jwtUtil.isAccessToken(claims)) {
			throw new BusinessException(WebSocketErrorCode.WEBSOCKET_NOT_ACCESS_TOKEN);
		}

		accessor.setUser(getAuthUser(claims));

		// 토큰 만료시각에 맞춰 세션 닫는 시간도 설정
		sessionManager.scheduleClose(accessor.getSessionId(), claims.getExpiration().toInstant());
	}

	private WebSocketAuthUser getAuthUser(Claims claims) {
		Long id = Long.parseLong(claims.getSubject());
		WebSocketUserType userType = WebSocketUserType.from(jwtUtil.getUserRole(claims));
		return new WebSocketAuthUser(id, userType);
	}

	private void closeAfterAuthFailure(StompHeaderAccessor accessor) {
		sessionManager.scheduleClose(accessor.getSessionId(), Instant.now().plus(AUTH_FAILURE_CLOSE_DELAY));
	}
}
