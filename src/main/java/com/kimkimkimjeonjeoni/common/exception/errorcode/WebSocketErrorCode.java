package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 웹 소켓 전용 에러코드
 *
 * <p> 웹 소켓에 한정되는 에러코드만 기재하고 HTTP와 공통으로 존재하는 에러가 있다면 해당 ErrorCode를 사용합니다.
 * <br> status 같은 경우 사용하지 않지만 HTTP 예외 처리와의 통일성을 위해 null로 처리하고 StompErrorBody에서 제외합니다.
 */
@Getter
@RequiredArgsConstructor
public enum WebSocketErrorCode implements ErrorCode {

	WEBSOCKET_USER_TYPE_NOT_ALLOWED("WEBSOCKET-001", "웹 소켓을 사용할 수 없는 사용자 유형입니다.", WebSocketErrorCode.NO_HTTP_STATUS),
	STOMP_UNSUPPORTED_REQUEST("WEBSOCKET-002", "지원하지 않는 STOMP 요청입니다.", WebSocketErrorCode.NO_HTTP_STATUS),

	// 이후 AuthErrorCode에서도 같은 에러 코드가 사용되면 해당 위치의 에러코드를 사용합니다.
	WEBSOCKET_NOT_ACCESS_TOKEN("WEBSOCKET-003", "액세스 토큰이 아닙니다.", WebSocketErrorCode.NO_HTTP_STATUS),

	WEBSOCKET_INACTIVE_USER("WEBSOCKET-004", "탈퇴했거나 비활성화된 계정입니다.", WebSocketErrorCode.NO_HTTP_STATUS);

	private static final int NO_HTTP_STATUS = -1;

	private final String code;
	private final String message;
	private final int status;
}
