package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConversationErrorCode implements ErrorCode {

	CONVERSATION_NOT_WAITING("CONVERSATION-001", "대기중인 상담이 아닙니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
