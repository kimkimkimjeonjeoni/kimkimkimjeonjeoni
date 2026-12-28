package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CartErrorCode implements ErrorCode {
	CART_STOCK_EXCEEDED("CART-001", "재고가 부족합니다.", 409),
	CART_ITEM_NOT_FOUND("CART-002", "장바구니에 담긴 상품을 찾을 수 없습니다.", 404),
	CART_COUPON_NOT_APPLICABLE("CART-003", "해당 상품에 사용할 수 없는 쿠폰입니다.", 409),
	CART_COUPON_NOT_IN_PERIOD("CART-004", "쿠폰 사용 기간이 아닙니다.", 409),
	CART_COUPON_MIN_AMOUNT_NOT_MET("CART-005", "쿠폰의 최소 주문 금액을 충족하지 않습니다.", 409),
	CART_COUPON_ALREADY_APPLIED("CART-006", "이미 다른 상품에 적용한 쿠폰입니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
