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
	ORDER_ITEM_NOT_FOUND("ORDER-004", "주문 상품을 찾을 수 없습니다.", 404),
	PRODUCT_NOT_ORDERABLE("ORDER-006", "주문할 수 없는 상품이 있습니다", 400),
	CART_EMPTY("ORDER-007", "장바구니가 비어있습니다.", 400),
	DUPLICATE_COUPON_USE("ORDER-008", "같은 쿠폰을 중복으로 사용할 수 없습니다.", 400),
	INSUFFICIENT_STOCK("ORDER-010", "재고가 부족한 상품이 있습니다.", 409),
	COUPON_NOT_STACKABLE("ORDER-011", "다른 쿠폰과 함께 사용할 수 없는 쿠폰이 있습니다", 400),
	NO_ORDERABLE_ITEM("ORDER-012", "주문할 수 있는 상품이 없습니다.", 400),
	ORDER_AMOUNT_CHANGED("ORDER-013", "주문 정보가 변경되었습니다. 주문서를 다시 확인해주세요.", 409),
	DELIVERY_ADDRESS_REQUIRED("ORDER-014", "배송지를 입력해주세요.", 400),
	IDEMPOTENCY_KEY_REUSED("ORDER-015", "이미 다른 주문에 사용한 멱등성 키입니다. 새로운 키로 다시 주문해주세요.", 409),
	ORDER_NOT_FOUND("ORDER-016", "주문을 찾을 수 없습니다", 404),
	INVALID_ORDER_STATUS("ORDER-017", "처리할 수 없는 주문 상태입니다.", 409),
	ORDER_ALREADY_PROCESSED("ORDER-018", "이미 결제되었거나 취소된 주문입니다. 주문 내역을 확인한 뒤 새로 주문해주세요.", 409),
	INVALID_ORDER_ITEM_STATUS("ORDER-019", "처리할 수 없는 주문 상품 상태입니다.", 409),
	ORDER_ITEM_HAS_ACTIVE_CLAIM("ORDER-020", "반품 · 교환이 진행 중인 상품은 구매 확정할 수 없습니다.", 409),
	INVALID_REFUND("ORDER-021", "환불 수량 또는 금액이 올바르지 않습니다.", 400),
	REFUND_EXCEEDS_ORDER_ITEM("ORDER-022", "주문 상품의 남은 수량이나 결제 금액을 넘어 환불할 수 없습니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
