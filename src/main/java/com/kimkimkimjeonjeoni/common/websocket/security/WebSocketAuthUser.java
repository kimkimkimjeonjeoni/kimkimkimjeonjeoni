package com.kimkimkimjeonjeoni.common.websocket.security;

import java.security.Principal;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class WebSocketAuthUser implements Principal {

	private final Long id;
	private final WebSocketUserType type; // 고객, 관리자 ID 중복 가능으로 type까지 명시

	@Override
	public String getName() {
		return getPrincipalName(type, id);
	}

	public static String getPrincipalName(WebSocketUserType type, Long id) {
		return type + ":" + id;
	}
}
