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

	// 구매할 수 없는 상품은 총금액에서 제외
	public static CartResponse from(List<CartItemDetailResponse> items) {
		long totalPrice = items.stream()
			.filter(CartItemDetailResponse::isAvailable)
			.mapToLong(item -> item.getPrice() * item.getQuantity())
			.sum();
		return new CartResponse(items, totalPrice);
	}
}
