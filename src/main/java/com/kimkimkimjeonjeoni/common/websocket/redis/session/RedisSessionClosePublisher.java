package com.kimkimkimjeonjeoni.common.websocket.redis.session;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.websocket.session.WebSocketCloseStatus;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/** 서버 간 세션 종료 전파용 (Redis Pub/Sub) 발행기 */
@Component
@RequiredArgsConstructor
public class RedisSessionClosePublisher {
	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	private final ChannelTopic redisSessionCloseChannel;

	public void publish(String principalName, WebSocketCloseStatus status) {
		String serializedMessage = objectMapper.writeValueAsString(
			RedisSessionCloseMessage.of(principalName, status));

		redisTemplate.convertAndSend(redisSessionCloseChannel.getTopic(), serializedMessage);
	}
}
