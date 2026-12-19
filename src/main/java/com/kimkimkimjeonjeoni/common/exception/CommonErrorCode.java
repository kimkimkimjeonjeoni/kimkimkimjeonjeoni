package com.kimkimkimjeonjeoni.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CommonErrorCode implements ErrorCode {

	INVALID_INPUT("COMMON-001", "입력값이 올바르지 않습니다.", 400),
	UNAUTHORIZED("COMMON-002", "인증이 필요합니다.", 401),
	FORBIDDEN("COMMON-003", "접근 권한이 없습니다.", 403),
	NOT_FOUND("COMMON-004", "요청한 리소스를 찾을 수 없습니다.", 404),
	INTERNAL_SERVER_ERROR("COMMON-005", "서버 내부 오류가 발생했습니다.", 500),
	METHOD_NOT_ALLOWED("COMMON-006", "지원하지 않는 HTTP 메서드입니다.", 405),
	UNSUPPORTED_MEDIA_TYPE("COMMON-007", "지원하지 않는 Content-Type입니다.", 415),
	DATA_CONFLICT("COMMON-008", "데이터 충돌이 발생했습니다.", 409),
	PAYLOAD_TOO_LARGE("COMMON-009", "업로드 가능한 파일 크기를 초과했습니다.", 413),
	EXPIRED_TOKEN("COMMON-010", "만료된 JWT 토큰입니다.", 401),
	INVALID_TOKEN("COMMON-011", "유효하지 않은 JWT 토큰입니다.", 401),
	NOT_ACCEPTABLE("COMMON-012", "요청한 응답 형식(Accept)을 지원하지 않습니다.", 406);

	private final String code;
	private final String message;
	private final int status;

}
