package com.kimkimkimjeonjeoni.domain.conversation.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SystemMessage {
	CONVERSATION_STARTED("문의가 시작되었습니다."),
	ADMIN_ASSIGNED("상담사가 배정되었습니다."),
	ADMIN_RELEASED("상담사가 담당 해제되었습니다."),
	CONVERSATION_CLOSED("상담이 종료되었습니다."),
	CUSTOMER_LEFT("고객이 문의를 나갔습니다.");

	private final String content;
}
