package com.kimkimkimjeonjeoni.common.websocket.session;

import org.springframework.web.socket.CloseStatus;

import lombok.Getter;

@Getter
public enum WebSocketCloseStatus {
	AUTHENTICATION_FAILED(4001), // 토큰 만료, 탈퇴 또는 비활성 등
	AUTHORIZATION_FAILED(4002); // 권한 변경 (담당 해제 등)

	private final CloseStatus status;

	WebSocketCloseStatus(int code) {
		this.status = new CloseStatus(code, name());
	}
}
