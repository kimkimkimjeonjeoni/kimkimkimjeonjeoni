package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderErrorCode implements ErrorCode {
	INVALID_ORDER("ORDER-001", "주문 정보가 올바르지 않습니다.", 400),
	INVALID_ORDER_AMOUNT("ORDER-002", "주문 금액이 올바르지 않습니다.", 400),
	INVALID_ORDER_QUANTITY("ORDER-003", "주문 수량은 1개 이상이어야 합니다.", 400),
	PRODUCT_NOT_ORDERABLE("ORDER-004", "주문할 수 없는 상품이 있습니다", 400),
	CART_EMPTY("ORDER-005", "장바구니가 비어있습니다.", 400),
	DUPLICATE_COUPON_USE("ORDER-006", "같은 쿠폰을 중복으로 사용할 수 없습니다.", 400),
	ORDER_ITEM_NOT_FOUND("ORDER-007", "주문을 찾을 수 없습니다.", 404),
	INSUFFICIENT_STOCK("ORDER-008", "재고가 부족한 상품이 있습니다.", 409),
	COUPON_NOT_STACKABLE("ORDER-009", "다른 쿠폰과 함께 사용할 수 없는 쿠폰이 있습니다", 400),
	NO_ORDERABLE_ITEM("ORDER-010", "주문할 수 있는 상품이 없습니다.", 400),
	ORDER_AMOUNT_CHANGED("ORDER-011", "주문 금액이 변경되었습니다. 주문서를 다시 확인해주세요.", 409);

	private final String code;
	private final String message;
	private final int status;
}
