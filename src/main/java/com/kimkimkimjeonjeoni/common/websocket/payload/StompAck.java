package com.kimkimkimjeonjeoni.common.websocket.payload;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.websocket.error.StompError;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * STOMP SEND에 대한 ACK (개인 구독 경로)
 *
 * <p> ACK 사용 시 {@link StompMessagePayload}의 data 필드에 적용
 * <p> clientRequestId를 통해 클라가 요청-ACK 매핑 가능
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class StompAck {
	private final String clientRequestId;

	@JsonInclude(JsonInclude.Include.NON_NULL)
	private final StompError error;

	static StompAck success(String clientRequestId) {
		return new StompAck(clientRequestId, null);
	}

	static StompAck fail(String clientRequestId, ErrorCode errorCode) {
		return new StompAck(clientRequestId, StompError.from(errorCode));
	}
}
