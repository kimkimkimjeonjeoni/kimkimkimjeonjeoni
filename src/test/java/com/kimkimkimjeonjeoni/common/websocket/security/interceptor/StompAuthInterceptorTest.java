package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import static com.kimkimkimjeonjeoni.common.security.jwt.JwtFixture.*;
import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.*;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.FieldSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.WebSocketErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketUserType;
import com.kimkimkimjeonjeoni.common.websocket.session.WebSocketSessionManager;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

/**
 * STOMP 인증 인터셉터 테스트
 *
 * <p> 요청 종류별 인증 통과·차단, 계정 상태 확인과 연결 종료 예약(JWT 만료시)을 검증
 * <br> (토큰 : JwtFixture, 세션 관리자·계정 레포지토리 : mock)
 */
@ExtendWith(MockitoExtension.class)
class StompAuthInterceptorTest {

	// 메시지에 등록 후 인터셉터가 같은 세션ID로 sessionManager의 scheduleClose를 호출했는지 확인에 필요
	private static final String SESSION_ID = "session-1";

	// 인증 실패가 되는 Authorization 헤더 및 각 에러 코드. CONNECT, STOMP 인증 실패 케이스에 사용
	private static final List<Arguments> FAILED_AUTHORIZATIONS = List.of(
		argumentSet("헤더 없음", null, AuthErrorCode.INVALID_TOKEN),
		argumentSet("Bearer 접두사 없음", withoutBearer(accessToken(1L, UserRole.CUSTOMER)), AuthErrorCode.INVALID_TOKEN),
		argumentSet("만료된 토큰", expiredToken(), AuthErrorCode.EXPIRED_TOKEN),
		argumentSet("위조된 토큰", forgedToken(), AuthErrorCode.INVALID_TOKEN),
		// bearer 안 붙이면 액세스 토큰 여부 확인 전에 접두사가 없어 예외. 리프레시로 인한 예외 확인을 위해 bearer 추가
		argumentSet("리프레시 토큰", bearer(refreshToken(1L, UserRole.CUSTOMER)),
			WebSocketErrorCode.WEBSOCKET_NOT_ACCESS_TOKEN),
		argumentSet("웹 소켓 불가 사용자 유형", accessToken(1L, UserRole.SELLER),
			WebSocketErrorCode.WEBSOCKET_USER_TYPE_NOT_ALLOWED));

	// 인터셉터가 해당 객체의 scheduleClose를 호출했는지 확인
	@Mock
	private WebSocketSessionManager sessionManager;

	// 계정 상태 확인용. 설정하지 않으면 exists가 false라 탈퇴·비활성 계정으로 동작
	@Mock
	private AdminRepository adminRepository;

	@Mock
	private CustomerRepository customerRepository;

	// 테스트 대상
	private StompAuthInterceptor interceptor;

	@BeforeEach
	void setUp() {
		interceptor = new StompAuthInterceptor(JWT_UTIL, sessionManager, adminRepository, customerRepository);
	}

	@DisplayName("heartbeat일 경우 통과한다")
	@Test
	void allowHeartbeat() {
		Message<byte[]> message = heartbeat();
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
	}

	@DisplayName("DISCONNECT일 경우 통과한다")
	@Test
	void allowDisconnect() {
		Message<byte[]> message = message(StompCommand.DISCONNECT, null);
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
	}

	// --------------- CONNECT, STOMP ----------------

	@DisplayName("유효한 액세스 토큰일 경우 인증 객체를 등록하고 토큰 만료 시각에 연결 종료를 예약한다")
	@ParameterizedTest(name = "{0}")
	@EnumSource(value = StompCommand.class, names = {"CONNECT", "STOMP"})
	void authenticate(StompCommand command) {
		when(customerRepository.existsByIdAndDeletedAtIsNull(1L)).thenReturn(true); // 활성 회원
		String authorization = accessToken(1L, UserRole.CUSTOMER);
		Message<byte[]> message = message(command, authorization);

		assertThat(interceptor.preSend(message, null)).isSameAs(message);

		WebSocketAuthUser user = (WebSocketAuthUser)(getAccessor(message).getUser());

		assertThat(user.getId()).isEqualTo(1L);
		assertThat(user.getType()).isEqualTo(WebSocketUserType.CUSTOMER);

		verify(sessionManager).scheduleCloseOnExpiry(SESSION_ID, expirationOf(authorization));
	}

	@DisplayName("인증이 실패하면 예외를 던진다")
	@ParameterizedTest
	@FieldSource("FAILED_AUTHORIZATIONS")
	void throwWhenAuthenticationFailed(String authorization, ErrorCode code) {
		Message<byte[]> message = message(StompCommand.CONNECT, authorization);

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(code);
	}

	// --------------- 계정 상태 ----------------

	@DisplayName("비활성 관리자일 경우 예외를 던진다")
	@Test
	void throwWhenInactiveAdmin() {
		// adminRepository 설정 없음 → 비활성
		Message<byte[]> message = message(StompCommand.CONNECT, accessToken(1L, UserRole.ADMIN));

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(WebSocketErrorCode.WEBSOCKET_INACTIVE_USER);
	}

	@DisplayName("탈퇴한 회원일 경우 예외를 던진다")
	@Test
	void throwWhenWithdrawnCustomer() {
		// customerRepository 설정 없음 → 탈퇴
		Message<byte[]> message = message(StompCommand.CONNECT, accessToken(1L, UserRole.CUSTOMER));

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(WebSocketErrorCode.WEBSOCKET_INACTIVE_USER);
	}

	// --------------- 그 외 command ----------------

	@DisplayName("인증 객체가 있으면 통과한다")
	@ParameterizedTest(name = "{0}")
	@EnumSource(value = StompCommand.class, names = {"SEND", "SUBSCRIBE", "UNSUBSCRIBE"})
	void allowAuthenticatedRequest(StompCommand command) {
		Message<byte[]> message = authenticatedMessage(command);
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
	}

	@DisplayName("인증 객체가 없으면 예외를 던진다")
	@ParameterizedTest(name = "{0}")
	@EnumSource(value = StompCommand.class, names = {"SEND", "SUBSCRIBE", "UNSUBSCRIBE"})
	void throwWhenUnauthenticated(StompCommand command) {
		Message<byte[]> message = message(command, null);

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(AuthErrorCode.UNAUTHORIZED);
	}

	// 인증 안 된 메시지 생성
	private Message<byte[]> message(StompCommand command, String authorization) {
		StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
		accessor.setSessionId(SESSION_ID);
		if (authorization != null) {
			accessor.addNativeHeader(HttpHeaders.AUTHORIZATION, authorization);
		}
		accessor.setLeaveMutable(true); // 이후 인증 객체가 들어가야 하므로 수정 허용
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}

	// 인증된 메시지 생성 (연결 외 command에서 사용)
	private Message<byte[]> authenticatedMessage(StompCommand command) {
		Message<byte[]> message = message(command, null);
		getAccessor(message).setUser(new WebSocketAuthUser(1L, WebSocketUserType.CUSTOMER));
		return message;
	}

	private Message<byte[]> heartbeat() {
		StompHeaderAccessor accessor = StompHeaderAccessor.createForHeartbeat();
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}

	private static String withoutBearer(String authorization) {
		return authorization.substring(JwtUtil.BEARER_PREFIX.length());
	}

	private static String bearer(String authorization) {
		return JwtUtil.BEARER_PREFIX + authorization;
	}

	private static StompHeaderAccessor getAccessor(Message<?> message) {
		return StompHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
	}

	private static Instant expirationOf(String authorization) {
		return JWT_UTIL.extractClaims(withoutBearer(authorization)).getExpiration().toInstant();
	}
}
