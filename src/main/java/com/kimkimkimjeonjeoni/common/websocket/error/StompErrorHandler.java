package com.kimkimkimjeonjeoni.common.websocket.error;

import java.util.Optional;

import org.jspecify.annotations.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CommonErrorCode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

/**
 * STOMP 에러 핸들러
 *
 * <p> 인터셉터 등에서 인증/인가, 메시지 처리 중 발생한 예외를 ERROR 프레임으로 변환
 * <br> ErrorCode 기반으로 StompError를 생성 후 JSON 직렬화하여 반환
 *
 * <p> ERROR 프레임 전송 시 StompSubProtocolHandler가 해당 세션 연결 끊음
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StompErrorHandler extends StompSubProtocolErrorHandler {

	private final ObjectMapper objectMapper;

	@Override
	protected Message<byte[]> handleInternal(StompHeaderAccessor errorHeaderAccessor, byte[] errorPayload,
		@Nullable
		Throwable cause,
		@Nullable
		StompHeaderAccessor clientHeaderAccessor) {

		String sessionId = (clientHeaderAccessor != null) ? clientHeaderAccessor.getSessionId() : null;
		StompError body = toErrorBody(cause, sessionId);

		errorHeaderAccessor.setMessage(body.getCode()); // 클라에서 헤더로 바로 확인 가능
		errorHeaderAccessor.setContentType(MimeTypeUtils.APPLICATION_JSON);

		return MessageBuilder.createMessage(objectMapper.writeValueAsBytes(body),
			errorHeaderAccessor.getMessageHeaders());
	}

	// TODO : 요청 프레임 형식 오류의 경우 따로 빼서 클라 오류 처리 (현재: 서버 내부 오류로 처리되고 DISCONNECT)
	private StompError toErrorBody(Throwable cause, String sessionId) {
		Optional<BusinessException> businessException = getBusinessException(cause);

		if (businessException.isEmpty()) {
			log.error("STOMP 서버 내부 오류. sessionId={}", sessionId, cause);
			return StompError.from(CommonErrorCode.INTERNAL_SERVER_ERROR);
		}

		ErrorCode code = businessException.get().getErrorCode();
		log.warn("STOMP 클라이언트 오류. sessionId={}, code={}", sessionId, code.getCode());
		return StompError.from(code);
	}

	// 채널이 예외를 MessageDeliveryException으로 래핑하므로 cause를 따라가며 비즈니스 예외 찾음
	private Optional<BusinessException> getBusinessException(Throwable cause) {
		while (cause != null) {
			if (cause instanceof BusinessException) {
				return Optional.of((BusinessException)cause);
			}

			cause = cause.getCause();
		}
		return Optional.empty(); // 없을 경우 서버쪽 예외
	}
}
