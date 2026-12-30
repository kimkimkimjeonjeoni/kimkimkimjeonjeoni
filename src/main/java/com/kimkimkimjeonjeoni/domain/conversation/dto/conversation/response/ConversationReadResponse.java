package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response;

import com.kimkimkimjeonjeoni.domain.conversation.enums.SenderType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ConversationReadResponse {
	private final SenderType sender;
	private final Long lastReadMessageId;

	public static ConversationReadResponse of(SenderType sender, Long lastReadMessageId) {
		return new ConversationReadResponse(sender, lastReadMessageId);
	}
}
