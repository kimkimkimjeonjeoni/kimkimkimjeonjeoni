package com.kimkimkimjeonjeoni.domain.conversation.event;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayload;
import com.kimkimkimjeonjeoni.common.websocket.payload.StompMessagePayloadType;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ConversationMessageEventListener {

	private static final String CONVERSATION_TOPIC_PREFIX = "/topic/conversations/";

	private final SimpMessagingTemplate messagingTemplate;

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void broadcast(ConversationMessageCreatedEvent event) {
		messagingTemplate.convertAndSend(
			CONVERSATION_TOPIC_PREFIX + event.getConversationId(),
			StompMessagePayload.of(StompMessagePayloadType.CONVERSATION_NEW_MESSAGE, event.getResponse()));
	}
}
