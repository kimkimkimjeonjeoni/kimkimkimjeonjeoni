package com.kimkimkimjeonjeoni.domain.order.component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;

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
	private final Map<Long, TimeSaleOrderInfo> timeSales;
	private final Map<Long, Long> regularPrices;

	public static OrderTarget of(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		List<Long> excludedCartItemIds, Map<Long, TimeSaleOrderInfo> timeSales,
		Map<Long, ProductOrderInfo> regularProducts) {

		Map<Long, Long> regularPrices = new HashMap<>();
		timeSales.keySet().forEach(productId -> {
			ProductOrderInfo product = regularProducts.get(productId);
			if (product != null) {
				regularPrices.put(productId, product.getPrice());
			}
		});

		return new OrderTarget(cartItems, products, excludedCartItemIds, Map.copyOf(timeSales),
			Map.copyOf(regularPrices));
	}

	public static OrderTarget of(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		List<Long> excludedCartItemIds) {
		return of(cartItems, products, excludedCartItemIds, Map.of(), Map.of());
	}

	// 상품이 타임세일 중이면 타임세일 상품 ID, 아니면 null
	public Long getTimeSaleProductId(Long productId) {
		TimeSaleOrderInfo timeSale = timeSales.get(productId);
		return timeSale == null ? null : timeSale.getTimeSaleProductId();
	}

	public Long getRegularPrice(Long productId) {
		return regularPrices.get(productId);
	}

}
