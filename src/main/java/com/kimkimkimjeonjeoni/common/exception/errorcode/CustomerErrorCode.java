package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CustomerErrorCode implements ErrorCode {

	DUPLICATE_LOGIN_ID("CUSTOMER-001", "이미 존재하는 아이디입니다.", 409),
	DUPLICATE_EMAIL("CUSTOMER-002", "이미 존재하는 이메일입니다.", 409),
	CUSTOMER_NOT_FOUND("CUSTOMER-003", "존재하지 않는 회원입니다.", 404),
	INVALID_CURRENT_PASSWORD("CUSTOMER-004", "현재 비밀번호가 올바르지 않습니다.", 400),
	SAME_AS_CURRENT_PASSWORD("CUSTOMER-005", "새 비밀번호는 현재 비밀번호와 달라야 합니다.", 400),
	SUSPENDED_CUSTOMER("CUSTOMER-006", "정지된 회원입니다.", 403),
	SAME_AS_CURRENT_STATUS("CUSTOMER-007", "새 상태는 현재 상태와 달라야 합니다.", 400);

	private final String code;
	private final String message;
	private final int status;
}
