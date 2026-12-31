package com.kimkimkimjeonjeoni.common.websocket.redis.stomp;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayload;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 서버 간 STOMP 메시지 전파용 (Redis Pub/Sub) 메시지
 *
 * <p> 받은 서버의 {@link RedisStompSubscriber}가 payload를 destination으로 전송
 * <p> Jackson이 역직렬화 시 해당 생성자를 사용하도록 @JsonCreator
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE, onConstructor_ = @JsonCreator)
public class RedisStompMessage {
	private final String destination;
	private final StompMessagePayload<?> payload;

	public static RedisStompMessage of(String destination, StompMessagePayload<?> payload) {
		return new RedisStompMessage(destination, payload);
	}
}
