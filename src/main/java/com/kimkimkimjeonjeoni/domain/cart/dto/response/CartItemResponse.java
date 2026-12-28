package com.kimkimkimjeonjeoni.domain.cart.dto.response;

import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CartItemResponse {

	private final Long cartItemId;
	private final Long productId;
	private final int quantity;
	private final Long memberCouponId;

	public static CartItemResponse from(CartItem cartItem) {
		return new CartItemResponse(
			cartItem.getId(),
			cartItem.getProductId(),
			cartItem.getQuantity(),
			cartItem.getMemberCouponId());
	}
}
