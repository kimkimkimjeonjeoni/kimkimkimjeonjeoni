package com.kimkimkimjeonjeoni.domain.cart.dto.response;

import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CartItemDetailResponse {

	private final Long cartItemId;
	private final Long productId;
	private final String productName;
	private final String thumbnailUrl;
	private final long price;
	private final int quantity;
	private final int stock;
	private final boolean available;

	public static CartItemDetailResponse of(CartItem cartItem, Product product, boolean available) {
		return new CartItemDetailResponse(cartItem.getId(), product.getId(), product.getName(),
			product.getThumbnailUrl(), product.getPrice(), cartItem.getQuantity(), product.getStock(), available);
	}
}
