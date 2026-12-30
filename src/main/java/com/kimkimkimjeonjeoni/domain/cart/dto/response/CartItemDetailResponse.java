package com.kimkimkimjeonjeoni.domain.cart.dto.response;

import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;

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
	private final long price; // 실제 판매 가격 (타임세일 중이면 세일가)
	private final long regularPrice; // 정가
	private final boolean timeSale; // 타임세일 적용 여부
	private final int quantity;
	private final Long memberCouponId;
	private final long discountAmount;
	private final boolean onSale;
	private final boolean soldOut;
	private final boolean available;

	// 판매 중이 아니면 심사 전 이름과 썸네일이 보이지 않게 비운다
	public static CartItemDetailResponse of(CartItem cartItem, Product product, TimeSaleProduct timeSale,
		boolean onSale, long discountAmount) {
		boolean available = onSale
			&& product.getStock() >= cartItem.getQuantity()
			&& (timeSale == null
				|| timeSale.getLimitQuantity() - timeSale.getSoldQuantity() >= cartItem.getQuantity());

		return new CartItemDetailResponse(
			cartItem.getId(),
			product.getId(),
			onSale ? product.getName() : null,
			onSale ? product.getThumbnailUrl() : null,
			timeSale == null ? product.getPrice() : timeSale.getSalePrice(),
			product.getPrice(),
			timeSale != null,
			cartItem.getQuantity(),
			cartItem.getMemberCouponId(),
			available ? discountAmount : 0, // 구매할 수 없는 상품은 할인하지 않는다
			onSale,
			product.isSoldOut(),
			available);
	}
}
