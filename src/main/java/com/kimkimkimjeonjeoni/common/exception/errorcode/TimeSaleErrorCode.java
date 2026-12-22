package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TimeSaleErrorCode implements ErrorCode {

	INVALID_TIME_SALE_PERIOD("TIMESALE-001", "타임세일 종료 시각은 시작 시각보다 뒤여야 합니다.", 400),
	DUPLICATE_TIME_SALE_PRODUCT("TIMESALE-002", "같은 상품을 한 타임세일에 두 번 등록할 수 없습니다.", 400);

	private final String code;
	private final String message;
	private final int status;
}
