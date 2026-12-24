package com.kimkimkimjeonjeoni.common.websocket.security;

import java.util.List;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.WebSocketErrorCode;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * 웹 소켓 사용 가능 사용자 유형
 *
 * <p> Connect 시점에 인증된 사용자의 UserRole을 기반으로 웹 소켓을 사용할 수 있는지 추가 검사
 * <br> 웹 소켓을 사용할 수 있는 모든 사용자 유형 기재
 * <p> 웹 소켓을 사용하는 도메인별 인가 규칙은 각 도메인 내 인가 인터셉터에서 수행
 * <br> ex) 채팅은 Customer, Admin만 가능하고 본인의 채팅방만 접근 가능
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public enum WebSocketUserType {
	CUSTOMER(UserRole.CUSTOMER),
	ADMIN(UserRole.ADMIN);

	private final UserRole userRole;

	// 불필요한 배열 복사 방지. 2개라 정적 Map 캐싱 등 조회 성능은 고려하지 않음.
	private static final List<WebSocketUserType> ALL = List.of(values());

	// UserRole -> WebSocketUserType 변환
	public static WebSocketUserType from(UserRole userRole) {
		return ALL.stream()
			.filter(type -> type.userRole == userRole)
			.findFirst()
			.orElseThrow(()->
				new BusinessException(WebSocketErrorCode.WEBSOCKET_USER_TYPE_NOT_ALLOWED));
	}
}
