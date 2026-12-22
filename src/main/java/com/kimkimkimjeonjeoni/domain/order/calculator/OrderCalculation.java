package com.kimkimkimjeonjeoni.domain.order.calculator;

import java.util.List;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCalculation {
	private final List<OrderItemCalculation> items;
	private final long totalProductAmount;
	private final long totalSellerDiscountAmount; // 셀러 쿠폰
	private final long totalPlatformDiscountAmount; // 플랫폼 · 등급 쿠폰
	private final long deliveryFee;

	public static OrderCalculation of(List<OrderItemCalculation> items, long deliveryFee) {
		long totalProductAmount = items.stream().mapToLong(OrderItemCalculation::getProductAmount).sum();
		long totalSellerDiscountAmount = items.stream().mapToLong(OrderItemCalculation::getSellerDiscountAmount).sum();
		long totalPlatformDiscountAmount = items.stream()
			.mapToLong(OrderItemCalculation::getPlatformDiscountAmount)
			.sum();
		return new OrderCalculation(List.copyOf(items), totalProductAmount, totalSellerDiscountAmount,
			totalPlatformDiscountAmount, deliveryFee);
	}

	public List<String> getProductNames() {
		return items.stream().map(item -> item.getProduct().getName()).toList();
	}

	public long getPaymentAmount() {
		return totalProductAmount - getTotalDiscountAmount() + deliveryFee;
	}

	public long getTotalDiscountAmount() {
		return totalSellerDiscountAmount + totalPlatformDiscountAmount;
	}

}
