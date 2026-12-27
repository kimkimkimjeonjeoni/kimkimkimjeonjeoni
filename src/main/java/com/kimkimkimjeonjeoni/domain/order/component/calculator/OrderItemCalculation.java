package com.kimkimkimjeonjeoni.domain.order.component.calculator;

import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderItemCalculation {

	private final CartItemInfo cartItem;
	private final ProductOrderInfo product;
	private final Long sellerCouponId;
	private final long sellerDiscountAmount;
	private final long platformDiscountAmount;

	public static OrderItemCalculation of(CartItemInfo cartItem, ProductOrderInfo product, Long sellerCouponId,
		long sellerDiscountAmount) {
		return new OrderItemCalculation(cartItem, product, sellerCouponId, sellerDiscountAmount, 0);
	}

	public OrderItemCalculation withPlatformDiscount(long platformDiscountAmount) {
		return new OrderItemCalculation(cartItem, product, sellerCouponId, sellerDiscountAmount,
			platformDiscountAmount);
	}

	public int getQuantity() {
		return cartItem.getQuantity();
	}

	public long getProductAmount() {
		return product.calculateAmount(getQuantity());
	}

	public long getAmountAfterSellerDiscount() {
		return getProductAmount() - sellerDiscountAmount;
	}

	public long getDiscountAmount() {
		return sellerDiscountAmount + platformDiscountAmount;
	}

}
