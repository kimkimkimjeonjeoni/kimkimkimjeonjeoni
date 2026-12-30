package com.kimkimkimjeonjeoni.domain.conversation.event;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.kimkimkimjeonjeoni.common.config.AsyncConfig;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayload;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayloadType;
import com.kimkimkimjeonjeoni.common.websocket.redis.stomp.RedisStompPublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class ConversationMessageEventListener {

	private static final String CONVERSATION_TOPIC_PREFIX = "/topic/conversations/";

	private final RedisStompPublisher redisPublisher;

	// 별도 스레드로 레디스 발행. (기존 스레드에서 응답은 발행 기다리지 않고 레디스 발행 예외와도 무관)
	@Async(AsyncConfig.REDIS_PUBLISH_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void publishNewMessage(ConversationMessageCreatedEvent event) {
		try {
			redisPublisher.publish(
				CONVERSATION_TOPIC_PREFIX + event.getConversationId(),
				StompMessagePayload.of(StompMessagePayloadType.CONVERSATION_NEW_MESSAGE, event.getResponse()));
		} catch (Exception e) { // 실시간 전달 실패 시 로깅
			log.error("STOMP 메시지 Redis 발행 실패. conversationId={} messageId={}",
				event.getConversationId(), event.getResponse().getConversationMessageId(), e);
		}
	}
}
