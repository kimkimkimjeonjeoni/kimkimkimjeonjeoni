package com.kimkimkimjeonjeoni.common.websocket.error;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * STOMP 에러 내용
 *
 * <p> ERROR 프레임 본문, MESSAGE 프레임 실패 ACK의 error 필드로 사용
 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class StompError {

	private final String code;
	private final String message;

	public static StompError from(ErrorCode errorCode) {
		return new StompError(errorCode.getCode(), errorCode.getMessage());
	}
}
