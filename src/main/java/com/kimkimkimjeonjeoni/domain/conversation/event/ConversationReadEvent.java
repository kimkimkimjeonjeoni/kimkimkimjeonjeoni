package com.kimkimkimjeonjeoni.domain.conversation.event;

import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response.ConversationReadResponse;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConversationReadEvent {
	private final Long conversationId;
	private final ConversationReadResponse response;

	public static ConversationReadEvent of(Long conversationId, ConversationReadResponse response) {
		return new ConversationReadEvent(conversationId, response);
	}
}
