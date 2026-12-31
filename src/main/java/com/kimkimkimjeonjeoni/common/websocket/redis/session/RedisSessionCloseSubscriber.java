package com.kimkimkimjeonjeoni.common.websocket.redis.session;

import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.websocket.session.WebSocketSessionCloser;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/** 서버 간 세션 종료 전파용 (Redis Pub/Sub) 구독기 */
@Component
@RequiredArgsConstructor
public class RedisSessionCloseSubscriber implements MessageListener {
	private final ObjectMapper objectMapper;
	private final WebSocketSessionCloser sessionCloser;

	@Override
	public void onMessage(Message message, byte @Nullable [] pattern) {
		RedisSessionCloseMessage sessionCloseMessage = objectMapper.readValue(message.getBody(),
			RedisSessionCloseMessage.class);

		sessionCloser.closeLocal(
			sessionCloseMessage.getPrincipalName(), sessionCloseMessage.getStatus());
	}
}
