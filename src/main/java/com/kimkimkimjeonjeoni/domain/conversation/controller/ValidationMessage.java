package com.kimkimkimjeonjeoni.domain.conversation.controller;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ValidationMessage {

	static final String CONVERSATION_ID_POSITIVE = "conversationId는 양수여야 합니다.";
	static final String BEFORE_POSITIVE = "before는 양수여야 합니다.";
	static final String SIZE_POSITIVE = "size는 양수여야 합니다.";
	static final String SIZE_MAX = "size는 {value} 이하여야 합니다.";
}
