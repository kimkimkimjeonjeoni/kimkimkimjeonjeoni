package com.kimkimkimjeonjeoni.common.websocket.error;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * STOMP 에러 바디
 *
 * <p> ERROR 프레임 본문, MESSAGE 프레임 실패 ACK error 필드로 사용
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class StompErrorBody {

	private final String code;
	private final String message;

	public static StompErrorBody from(ErrorCode errorCode) {
		return new StompErrorBody(errorCode.getCode(), errorCode.getMessage());
	}
}
