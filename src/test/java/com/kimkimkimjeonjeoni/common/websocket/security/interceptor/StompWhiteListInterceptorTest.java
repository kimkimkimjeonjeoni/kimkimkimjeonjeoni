package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.WebSocketErrorCode;

/**
 * STOMP 메시지 허용 목록 인터셉터 테스트
 *
 * <p> heartbeat는 통과시키고, {@link StompAllowedRequest}의 판단에 따라 메시지가 통과/거부하는지 테스트
 * <br> 자세한 허용/거부 경우의 수는 {@link StompAllowedRequest}에서 단위 테스트로 수행합니다.
 *
 * <p> STOMP 스펙에 속하지 않은 메시지 형식은 StompSubProtocolHandler에서 예외를 터뜨려주기에 따로 검증하지 않습니다.
 */
class StompWhiteListInterceptorTest {
	private final StompWhiteListInterceptor interceptor = new StompWhiteListInterceptor();

	// 인터셉터를 거치고 정상적으로 동일한 message를 반환하는지 확인
	@DisplayName("heartbeat는 통과한다")
	@Test
	void allowHeartbeat() {
		Message<byte[]> message = heartbeat();
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
	}

	@DisplayName("허용된 요청은 통과한다")
	@Test
	void allowWhenExists() {
		Message<byte[]> message = message(StompCommand.SUBSCRIBE, "/topic/conversations/1");
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
	}

	@DisplayName("허용되지 않은 요청은 예외를 던진다")
	@Test
	void throwWhenNotExists() {
		Message<byte[]> message = message(StompCommand.BEGIN, null);
		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(WebSocketErrorCode.STOMP_UNSUPPORTED_REQUEST);
	}

	// StompDecoder가 요청을 해석하여 만드는 메시지와 동일하게 생성
	private Message<byte[]> message(StompCommand command, String destination) {
		StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
		accessor.setDestination(destination);
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}

	private Message<byte[]> heartbeat() {
		StompHeaderAccessor accessor = StompHeaderAccessor.createForHeartbeat();
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}
}
