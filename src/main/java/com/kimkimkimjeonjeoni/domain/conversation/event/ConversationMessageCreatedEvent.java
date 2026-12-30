package com.kimkimkimjeonjeoni.domain.conversation.event;

import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageResponse;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConversationMessageCreatedEvent {
	private final Long conversationId;
	private final ConversationMessageResponse response;

	public static ConversationMessageCreatedEvent of(Long conversationId, ConversationMessageResponse response) {
		return new ConversationMessageCreatedEvent(conversationId, response);
	}
}
