package com.kimkimkimjeonjeoni.domain.order.component;

import java.util.List;
import java.util.Map;

import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 주문 대상: 주문할 장바구니 상품 + 상품 정보 + 미리보기에서 제외한 상품
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderTarget {

	private final List<CartItemInfo> cartItems;
	private final Map<Long, ProductOrderInfo> products;
	private final List<Long> excludedCartItemIds;

	public static OrderTarget of(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		List<Long> excludedCartItemIds) {
		return new OrderTarget(cartItems, products, excludedCartItemIds);
	}
}
