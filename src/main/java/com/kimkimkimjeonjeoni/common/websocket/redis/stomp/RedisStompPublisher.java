package com.kimkimkimjeonjeoni.common.websocket.redis.stomp;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.config.RedisPubSubConfig;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayload;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/** 서버 간 STOMP 메시지 전파용 (Redis Pub/Sub) 발행기 */
@Component
@RequiredArgsConstructor
public class RedisStompPublisher {

	private final StringRedisTemplate redisTemplate;
	private final ObjectMapper objectMapper;

	/** {@link RedisPubSubConfig#redisStompChannel()} ()} */
	private final ChannelTopic redisStompChannel;

	public void publish(String destination, StompMessagePayload<?> payload) {
		String serializedMessage = objectMapper.writeValueAsString(RedisStompMessage.of(destination, payload));
		redisTemplate.convertAndSend(redisStompChannel.getTopic(), serializedMessage);
	}
}
