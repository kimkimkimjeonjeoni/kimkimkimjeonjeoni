package com.kimkimkimjeonjeoni.domain.order.component;

import java.util.List;
import java.util.Map;

import com.kimkimkimjeonjeoni.domain.coupon.dto.response.OrderCouponOptionResponse;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCouponOptions {

	private final Map<Long, List<OrderCouponOptionResponse>> sellerOptions;

	@Getter
	private final List<OrderCouponOptionResponse> platformOptions;

	public static OrderCouponOptions of(Map<Long, List<OrderCouponOptionResponse>> sellerOptionsByCartItemId,
		List<OrderCouponOptionResponse> platformOptions) {
		return new OrderCouponOptions(Map.copyOf(sellerOptionsByCartItemId), List.copyOf(platformOptions));
	}

	public List<OrderCouponOptionResponse> getSellerOptions(Long cartItemId) {
		return sellerOptions.getOrDefault(cartItemId, List.of());
	}
}
