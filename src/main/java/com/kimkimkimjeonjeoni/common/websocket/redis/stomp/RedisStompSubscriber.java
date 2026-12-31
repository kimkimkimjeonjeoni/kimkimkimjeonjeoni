package com.kimkimkimjeonjeoni.common.websocket.redis.stomp;

import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/** 서버 간 STOMP 메시지 전파용 (Redis Pub/Sub) 구독기 */
@Component
@RequiredArgsConstructor
public class RedisStompSubscriber implements MessageListener {

	private final SimpMessagingTemplate messagingTemplate;
	private final ObjectMapper objectMapper;

	@Override
	public void onMessage(Message message, byte @Nullable [] pattern) {
		RedisStompMessage redisStompMessage = objectMapper.readValue(message.getBody(), RedisStompMessage.class);
		messagingTemplate.convertAndSend(redisStompMessage.getDestination(), redisStompMessage.getPayload());
	}
}
