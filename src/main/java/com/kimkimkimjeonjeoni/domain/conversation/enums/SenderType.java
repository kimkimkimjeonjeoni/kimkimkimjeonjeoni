package com.kimkimkimjeonjeoni.domain.conversation.enums;

import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketUserType;

public enum SenderType {
	CUSTOMER,
	ADMIN,
	SYSTEM;

	// 웹 소켓 사용자 유형 -> 문의 사용 가능 유형
	public static SenderType from(WebSocketUserType type) {
		return switch (type) {
			case CUSTOMER -> CUSTOMER;
			case ADMIN -> ADMIN;
			// 웹 소켓 사용자 유형 추가시 컴파일 에러로 규칙 정의 강제
		};
	}
}
