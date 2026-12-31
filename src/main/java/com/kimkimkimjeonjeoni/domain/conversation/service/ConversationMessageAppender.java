package com.kimkimkimjeonjeoni.domain.conversation.service;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageResponse;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SystemMessage;
import com.kimkimkimjeonjeoni.domain.conversation.event.ConversationMessageCreatedEvent;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationMessageRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ConversationMessageAppender {

	private final ConversationMessageRepository messageRepository;
	private final ApplicationEventPublisher eventPublisher;

	// 읽음 포인터까지 최신화
	public void appendUserMessage(Conversation conversation, ConversationMessage message) {
		appendMessage(conversation, message);
		conversation.read(message.getSenderType(), message.getId());
	}

	public void appendSystemMessage(Conversation conversation, SystemMessage message) {
		appendMessage(conversation, ConversationMessage.createSystemMessage(conversation, message));
	}

	// 메시지 저장 -> 마지막 메시지 변경 -> 메시지 이벤트 발행
	private void appendMessage(Conversation conversation, ConversationMessage message) {
		ConversationMessage savedMessage = messageRepository.save(message);
		conversation.updateLastMessage(savedMessage.getId(), savedMessage.getContent(), savedMessage.getCreatedAt());

		// 커밋 성공 시 리스너가 Redis로 발행
		eventPublisher.publishEvent(ConversationMessageCreatedEvent.of(
			conversation.getId(), ConversationMessageResponse.from(savedMessage)));
	}
}
