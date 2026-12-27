package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConversationErrorCode implements ErrorCode {

	CONVERSATION_NOT_WAITING("CONVERSATION-001", "대기중인 상담이 아닙니다.", 409),
	CONVERSATION_NOT_FOUND("CONVERSATION-002", "채팅방이 존재하지 않습니다.", 404),
	CONVERSATION_ACCESS_DENIED("CONVERSATION-003", "채팅방 참여자가 아닙니다.", 403);

	private final String code;
	private final String message;
	private final int status;
}
