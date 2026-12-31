package com.kimkimkimjeonjeoni.common.websocket.redis.session;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.kimkimkimjeonjeoni.common.websocket.session.WebSocketCloseStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 서버 간 세션 종료 전파용 (Redis Pub/Sub) 메시지
 *
 * <p> 받은 서버의 {@link RedisSessionCloseSubscriber}가 WebSocketSessionCloser를 호출하여
 * <br> principalName과 매핑된 세션 ID들을 찾은 후 WebSocketSessionManager를 통해 종료
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE, onConstructor_ = @JsonCreator)
public class RedisSessionCloseMessage {
	private final String principalName;
	private final WebSocketCloseStatus status;

	public static RedisSessionCloseMessage of(String principalName, WebSocketCloseStatus status) {
		return new RedisSessionCloseMessage(principalName, status);
	}
}
