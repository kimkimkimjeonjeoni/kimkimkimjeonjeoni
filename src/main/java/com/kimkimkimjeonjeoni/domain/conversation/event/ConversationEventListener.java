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

/**
 * 문의 새 메시지, 읽음 처리 시 이벤트 기반 STOMP 메시지 Redis 발행
 *
 * <p> 비동기로 기존 스레드와 무관하게 처리 -> 응답은 발행을 기다리지 않고, 발행 실패와도 무관
 * <p> Redis 발행/수신 실패 시 실시간 전달 누락은 감수 -> 이후 클라는 재조회로 복구
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ConversationEventListener {

	private static final String CONVERSATION_TOPIC_PREFIX = "/topic/conversations/";

	private final RedisStompPublisher redisPublisher;

	@Async(AsyncConfig.REDIS_PUBLISH_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void publishNewMessage(ConversationMessageCreatedEvent event) {
		publish(event.getConversationId(), StompMessagePayload.of(
			StompMessagePayloadType.CONVERSATION_NEW_MESSAGE, event.getResponse()));
	}

	@Async(AsyncConfig.REDIS_PUBLISH_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void publishRead(ConversationReadEvent event) {
		publish(event.getConversationId(), StompMessagePayload.of(
			StompMessagePayloadType.CONVERSATION_READ, event.getResponse()));
	}

	private void publish(Long conversationId, StompMessagePayload<?> payload) {
		try {
			redisPublisher.publish(CONVERSATION_TOPIC_PREFIX + conversationId, payload);
		} catch (Exception e) {
			log.error("STOMP 메시지 Redis 발행 실패. type={} conversationId={}",
				payload.getType(), conversationId, e);
		}
	}
}
