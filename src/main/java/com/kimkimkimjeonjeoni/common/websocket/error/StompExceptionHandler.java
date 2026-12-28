package com.kimkimkimjeonjeoni.common.websocket.error;

import org.springframework.messaging.handler.annotation.MessageExceptionHandler;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.support.MethodArgumentNotValidException;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.annotation.SendToUser;
import org.springframework.web.bind.annotation.ControllerAdvice;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CommonErrorCode;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompAck;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayload;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompRequest;

import lombok.extern.slf4j.Slf4j;

/**
 * STOMP SEND (@MessageMapping) 처리 중 발생한 예외의 전역 처리기
 *
 * <p> 각 예외에 맞춰 개인 구독 경로로 실패 ACK 반환
 */
@Slf4j
@ControllerAdvice
public class StompExceptionHandler {

	@MessageExceptionHandler(BusinessException.class)
	@SendToUser(destinations = "/queue/ack", broadcast = false)
	public StompMessagePayload<StompAck> handleBusinessException(
		BusinessException exception,
		@Payload
		StompRequest request, SimpMessageHeaderAccessor accessor) {
		log.warn("STOMP 비즈니스 예외 sessionId={}, code={}", accessor.getSessionId(), exception.getErrorCode().getCode());
		return StompMessagePayload.ackFail(request.getClientRequestId(), exception.getErrorCode());
	}

	@MessageExceptionHandler(MethodArgumentNotValidException.class)
	@SendToUser(destinations = "/queue/ack", broadcast = false)
	public StompMessagePayload<StompAck> handleValidException(
		@Payload
		StompRequest request) {
		return StompMessagePayload.ackFail(request.getClientRequestId(), CommonErrorCode.INVALID_INPUT);
	}

	@MessageExceptionHandler(Exception.class)
	@SendToUser(destinations = "/queue/ack", broadcast = false)
	public StompMessagePayload<StompAck> handleException(
		Exception exception,
		@Payload
		StompRequest request, SimpMessageHeaderAccessor accessor) {
		log.error("STOMP SEND 처리 실패 sessionId={}", accessor.getSessionId(), exception);
		return StompMessagePayload.ackFail(request.getClientRequestId(), CommonErrorCode.INTERNAL_SERVER_ERROR);
	}
}
