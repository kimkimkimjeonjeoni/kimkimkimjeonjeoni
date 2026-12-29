package com.kimkimkimjeonjeoni.domain.cart.dto.response;

import java.util.List;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CartResponse {

	private final List<CartItemDetailResponse> items;
	private final long totalPrice;
	private final long totalDiscountAmount;
	private final long expectedPrice;
	private final boolean couponConflict;

	// 구매할 수 없는 상품은 총금액에서 제외
	public static CartResponse from(List<CartItemDetailResponse> items, boolean couponConflict) {
		long totalPrice = items.stream()
			.filter(CartItemDetailResponse::isAvailable)
			.mapToLong(item -> item.getPrice() * item.getQuantity())
			.sum();
		long totalDiscountAmount = items.stream()
			.mapToLong(CartItemDetailResponse::getDiscountAmount)
			.sum();
		return new CartResponse(items, totalPrice, totalDiscountAmount, totalPrice - totalDiscountAmount,
			couponConflict);
	}
}
