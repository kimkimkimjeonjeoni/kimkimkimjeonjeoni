package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CustomerErrorCode implements ErrorCode {

	DUPLICATE_LOGIN_ID("CUSTOMER-001", "이미 존재하는 아이디입니다.", 409),
	DUPLICATE_EMAIL("CUSTOMER-002", "이미 존재하는 이메일입니다.", 409),
	NOT_FOUND_CUSTOMER("CUSTOMER-003", "존재하지 않는 회원입니다.", 404);

	private final String code;
	private final String message;
	private final int status;
}
