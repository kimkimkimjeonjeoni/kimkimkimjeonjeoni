package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentErrorCode implements ErrorCode {
	INVALID_PAYMENT("PAYMENT-001", "결제 정보가 올바르지 않습니다.", 400),
	INVALID_PAYMENT_AMOUNT("PAYMENT-002", "결제 금액이 올바르지 않습니다.", 400),
	PAYMENT_NOT_FOUND("PAYMENT-003", "결제 정보를 찾을 수 없습니다", 404);

	private final String code;
	private final String message;
	private final int status;
}
