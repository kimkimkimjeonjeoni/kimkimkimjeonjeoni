package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.response;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerConversationCountResponse {
	private final Long unreadCount;

	public static CustomerConversationCountResponse from(Long unreadCount) {
		return new CustomerConversationCountResponse(unreadCount);
	}
}
