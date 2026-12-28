package com.kimkimkimjeonjeoni.common.websocket.payload;

import static com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayloadType.*;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * STOMP MESSAGE 프레임 payload
 *
 * <p> MESSAGE 프레임으로 구독 경로에 전송하는 payload의 공통 형식
 * <br> 같은 경로로 여러 이벤트가 전송될 수 있기에 type으로 구분한다.
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class StompMessagePayload<T> {
	private final StompMessagePayloadType type;
	private final T data;

	// 각 도메인 이벤트 payload 정적 팩토리 (ex. CONVERSATION_NEW_MESSAGE)

	public static <T> StompMessagePayload<T> of(StompMessagePayloadType type, T data) {
		return new StompMessagePayload<>(type, data);
	}

	// 공용 ACK payload 정적 팩토리

	public static StompMessagePayload<StompAck> ackSuccess(String clientRequestId) {
		return new StompMessagePayload<>(ACK_SUCCESS, StompAck.success(clientRequestId));
	}

	public static StompMessagePayload<StompAck> ackFail(String clientRequestId, ErrorCode errorCode) {
		return new StompMessagePayload<>(ACK_FAIL, StompAck.fail(clientRequestId, errorCode));
	}
}
