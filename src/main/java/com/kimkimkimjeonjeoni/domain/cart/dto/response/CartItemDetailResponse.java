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
	private final Long memberCouponId;
	private final long discountAmount;
	private final boolean onSale;
	private final boolean soldOut;
	private final boolean available;

	// 판매 중이 아니면 심사 전 이름과 썸네일이 보이지 않게 비운다
	public static CartItemDetailResponse of(CartItem cartItem, Product product, boolean onSale, long discountAmount) {

		boolean available = onSale && product.getStock() >= cartItem.getQuantity();

		return new CartItemDetailResponse(
			cartItem.getId(),
			product.getId(),
			onSale ? product.getName() : null,
			onSale ? product.getThumbnailUrl() : null,
			product.getPrice(),
			cartItem.getQuantity(),
			cartItem.getMemberCouponId(),
			available ? discountAmount : 0,
			onSale,
			product.isSoldOut(),
			onSale && product.getStock() >= cartItem.getQuantity());
	}
}
