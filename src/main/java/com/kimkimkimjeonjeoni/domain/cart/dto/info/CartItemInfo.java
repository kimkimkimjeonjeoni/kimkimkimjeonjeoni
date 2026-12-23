package com.kimkimkimjeonjeoni.domain.cart.dto.info;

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
}
