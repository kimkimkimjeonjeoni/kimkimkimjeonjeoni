package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConversationErrorCode implements ErrorCode {

	CONVERSATION_NOT_FOUND("CONVERSATION-001", "채팅방이 존재하지 않습니다.", 404),
	CONVERSATION_ACCESS_DENIED("CONVERSATION-002", "채팅방 참여자가 아닙니다.", 403),
	CONVERSATION_NOT_SENDABLE("CONVERSATION-003", "메시지를 보낼 수 없는 채팅방입니다.", 409),
	CONVERSATION_STATUS_NOT_CHANGEABLE("CONVERSATION-004", "채팅방 상태를 변경할 수 없습니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
