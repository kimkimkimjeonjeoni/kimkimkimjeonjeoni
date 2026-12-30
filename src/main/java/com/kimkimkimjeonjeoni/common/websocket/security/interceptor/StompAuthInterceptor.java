package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import static org.springframework.messaging.simp.stomp.StompCommand.*;

import java.time.Duration;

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
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketUserType;
import com.kimkimkimjeonjeoni.common.websocket.session.WebSocketSessionManager;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;

/**
 * STOMP 인증 인터셉터 (2)
 *
 * <p> CONNECT, STOMP일 경우, 인증을 수행하여 인증 객체를 웹 소켓 세션에 저장
 *
 * <p> CONNECT, STOMP, DISCONNECT 외의 모든 요청에 인증 객체가 존재하는지 확인
 *
 * <p> 예외들은 모두 StompSubProtocolHandler에서 에러 프레임으로 전송한 뒤 해당 세션을 끊음 (DISCONNECT)
 * <br> -> 이는 (프레임 해석 ~ 인바운드 채널 인터셉터) 모든 구간에 적용
 * <br> 토큰 만료의 경우, 구독이 계속 살아있을 수 있기에 스케줄러를 통해 만료 시각에 해당 세션도 끊음 (DISCONNECT)
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

	private final JwtUtil jwtUtil;
	private final WebSocketSessionManager sessionManager;
	private final AdminRepository adminRepository;
	private final CustomerRepository customerRepository;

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

		// 연결 요청일 때 인증 수행
		if (accessor.getCommand() == CONNECT || accessor.getCommand() == STOMP) {
			authenticate(accessor);
			return message;
		}

		// 나머지 요청들에 대해 인증 정보 확인
		if (accessor.getUser() == null) {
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

		WebSocketAuthUser authUser = getAuthUser(claims); // 웹 소켓 사용자 유형 검사 후 변환

		validateActiveUser(authUser);
		accessor.setUser(authUser);

		// 토큰 만료시각에 맞춰 세션 닫는 시간도 설정
		sessionManager.scheduleCloseOnExpiry(accessor.getSessionId(), claims.getExpiration().toInstant());
	}

	/**
	 * 계정 상태 확인
	 *
	 * <p> STOMP는 세션 기반이라 즉시 종료가 가능하므로 JWT 발급 이후 변경될 수 있는 계정 상태도 확인하여 종료
	 * <br> CONNECT 시 : 상태(탈퇴, 비활성화 등) 변경 계정 연결 거부 (연결당 DB 조회 한 번이라 비용 적음)
	 * <br> CONNECT 이후 : 토큰 만료 시각에 종료 TODO: 계정 상태 변경 이벤트로 세션 종료
	 *
	 * <p> 우선 모든 관리자가 상담이 가능하다고 가정. 이후 권한별 인가 구현 예정
	 */
	private void validateActiveUser(WebSocketAuthUser authUser) {
		boolean isActive = switch (authUser.getType()) {
			case ADMIN -> adminRepository.existsByIdAndStatus(authUser.getId(), AdminStatus.ACTIVE);
			case CUSTOMER -> customerRepository.existsByIdAndDeletedAtIsNull(authUser.getId());
			// 웹 소켓 사용자 유형 추가 시 컴파일 에러로 규칙 강제
		};

		if (!isActive) {
			throw new BusinessException(WebSocketErrorCode.WEBSOCKET_INACTIVE_USER);
		}
	}

	private WebSocketAuthUser getAuthUser(Claims claims) {
		Long id = Long.parseLong(claims.getSubject());
		WebSocketUserType userType = WebSocketUserType.from(jwtUtil.getUserRole(claims));
		return new WebSocketAuthUser(id, userType);
	}
}
