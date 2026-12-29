package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TimeSaleErrorCode implements ErrorCode {

	INVALID_TIME_SALE_PERIOD("TIMESALE-001", "타임세일 종료 시각은 시작 시각보다 뒤여야 합니다.", 400),
	DUPLICATE_TIME_SALE_PRODUCT("TIMESALE-002", "같은 상품을 한 타임세일에 두 번 등록할 수 없습니다.", 400),
	TIME_SALE_NOT_IN_PROGRESS("TIMESALE-003", "진행 중인 타임세일이 아닙니다.", 400),
	TIME_SALE_SOLD_OUT("TIMESALE-004", "타임세일 한정 수량이 모두 판매되었습니다.", 409),
	INVALID_RESTORE_QUANTITY("TIMESALE-005", "복구할 수량이 판매 수량보다 많습니다.", 400),
	INVALID_SALE_PRICE("TIMESALE-006", "타임세일 가격은 상품 가격보다 낮아야 합니다.", 400),
	INVALID_QUANTITY("TIMESALE-007", "수량은 1개 이상이어야 합니다.", 400),
	PRODUCT_NOT_APPROVED("TIMESALE-008", "승인된 상품만 타임세일에 등록할 수 있습니다.", 400),
	TIME_SALE_NOT_FOUND("TIMESALE-009", "타임세일을 찾을 수 없습니다.", 404),
	SELLER_SUSPENDED("TIMESALE-010", "정지된 셀러의 상품은 타임세일에 등록할 수 없습니다.", 400),
	TIME_SALE_PRODUCT_NOT_FOUND("TIMESALE-011", "타임세일 상품을 찾을 수 없습니다.", 404);

	private final String code;
	private final String message;
	private final int status;
}
