package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CartErrorCode implements ErrorCode {
	CART_STOCK_EXCEEDED("CART-001", "재고가 부족합니다.", 409),
	CART_ITEM_NOT_FOUND("CART-002", "장바구니에 담긴 상품을 찾을 수 없습니다.", 404);

	private final String code;
	private final String message;
	private final int status;
}
