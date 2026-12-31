package com.kimkimkimjeonjeoni.domain.conversation.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ValidationMessage {

	static final String CONVERSATION_ID_POSITIVE = "conversationId는 양수여야 합니다.";
}
