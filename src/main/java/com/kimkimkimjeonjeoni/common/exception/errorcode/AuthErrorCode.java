package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {

	UNAUTHORIZED("AUTH-001", "인증이 필요합니다.", 401),
	FORBIDDEN("AUTH-002", "접근 권한이 없습니다.", 403),
	EXPIRED_TOKEN("AUTH-003", "만료된 JWT 토큰입니다.", 401),
	INVALID_TOKEN("AUTH-004", "유효하지 않은 JWT 토큰입니다.", 401),
	INVALID_CREDENTIALS("AUTH-005", "아이디 또는 비밀번호가 올바르지 않습니다.", 401),
	TOO_MANY_LOGIN_ATTEMPTS("AUTH-006", "로그인 시도 횟수를 초과했습니다. 잠시 후 다시 시도해 주세요.", 429);

	private final String code;
	private final String message;
	private final int status;

}
