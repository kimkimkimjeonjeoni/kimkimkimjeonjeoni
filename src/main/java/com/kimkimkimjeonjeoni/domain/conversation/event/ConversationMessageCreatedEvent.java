package com.kimkimkimjeonjeoni.domain.conversation.event;

import com.kimkimkimjeonjeoni.domain.conversation.dto.message.ConversationMessageResponse;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class ConversationMessageCreatedEvent {
	private final Long conversationId;
	private final ConversationMessageResponse response;
}
