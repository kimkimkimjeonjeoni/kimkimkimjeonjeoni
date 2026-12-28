package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CommonErrorCode implements ErrorCode {

	INVALID_INPUT("COMMON-001", "입력값이 올바르지 않습니다.", 400),
	NOT_FOUND("COMMON-002", "요청한 리소스를 찾을 수 없습니다.", 404),
	INTERNAL_SERVER_ERROR("COMMON-003", "서버 내부 오류가 발생했습니다.", 500),
	METHOD_NOT_ALLOWED("COMMON-004", "지원하지 않는 HTTP 메서드입니다.", 405),
	UNSUPPORTED_MEDIA_TYPE("COMMON-005", "지원하지 않는 Content-Type입니다.", 415),
	DATA_CONFLICT("COMMON-006", "데이터 충돌이 발생했습니다.", 409),
	PAYLOAD_TOO_LARGE("COMMON-007", "업로드 가능한 파일 크기를 초과했습니다.", 413),
	NOT_ACCEPTABLE("COMMON-008", "요청한 응답 형식(Accept)을 지원하지 않습니다.", 406),
	LOCK_NOT_ACQUIRED("COMMON-009", "요청이 몰려 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.", 409);

	private final String code;
	private final String message;
	private final int status;

}
