package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderErrorCode implements ErrorCode {
	INVALID_ORDER("ORDER-001", "주문 정보가 올바르지 않습니다.", 400),
	INVALID_ORDER_AMOUNT("ORDER-002", "주문 금액이 올바르지 않습니다.", 400),
	INVALID_ORDER_QUANTITY("ORDER-003", "주문 수량은 1개 이상이어야 합니다", 400),
	;

	private final String code;
	private final String message;
	private final int status;
}
