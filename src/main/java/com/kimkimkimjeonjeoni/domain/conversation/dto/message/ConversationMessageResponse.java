package com.kimkimkimjeonjeoni.domain.conversation.dto.message;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.conversation.entity.ConversationMessage;
import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConversationMessageResponse {

	private final Long conversationMessageId;
	private final String clientRequestId;
	private final SenderType senderType;
	private final String content;
	private final LocalDateTime createdAt;

	public static ConversationMessageResponse from(ConversationMessage message) {
		return new ConversationMessageResponse(
			message.getId(),
			message.getClientMessageId(),
			message.getSenderType(),
			message.getContent(),
			message.getCreatedAt());
	}
}
