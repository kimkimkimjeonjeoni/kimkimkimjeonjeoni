package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import org.jspecify.annotations.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.WebSocketErrorCode;

/**
 * STOMP 허용 목록 인터셉터 (1)
 *
 * <p> 인증/인가와 관련 없이 정해놓은 규칙과 다른 비정상적인 접근 미리 차단
 * <br> {@link StompAllowedRequest}에 정의된 목록과 heartbeat만 허용
 *
 * <p> 참고) StompSubProtocolHandler:
 * <br> STOMP 메시지 스펙(프레임, heartbeat)에 없는 웹 소켓 메시지는 해석할 수 없어 미리 예외 -> 에러 프레임
 */
@Component
public class StompWhiteListInterceptor implements ChannelInterceptor {

	@Override
	public @Nullable Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

		// NPE 방지 (현재 구조에선 없음) || heartbeat일 경우
		if (accessor == null || accessor.isHeartbeat()) {
			return message;
		}

		if (!StompAllowedRequest.isAllowed(accessor.getCommand(), accessor.getDestination())) {
			throw new BusinessException(WebSocketErrorCode.STOMP_UNSUPPORTED_REQUEST);
		}

		return message;
	}
}
