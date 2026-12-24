package com.kimkimkimjeonjeoni.domain.cart.dto.info;

import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CartItemInfo {
	private final Long cartId;
	private final Long cartItemId;
	private final Long productId;
	private final int quantity;
	private final Long sellerCouponId;

	public static CartItemInfo from(CartItem cartItem) {
		return new CartItemInfo(
			cartItem.getCartId(),
			cartItem.getId(),
			cartItem.getProductId(),
			cartItem.getQuantity(),
			cartItem.getSellerCustomerCouponId());
	}
}
