package com.kimkimkimjeonjeoni.domain.order.component.calculator;

import java.util.List;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCalculation {
	private final List<OrderItemCalculation> items;
	private final long totalProductAmount;
	private final long totalSellerDiscountAmount;
	private final long totalPlatformDiscountAmount;
	private final long deliveryFee;
	private final Long platformCouponId;

	public static OrderCalculation of(List<OrderItemCalculation> items, Long platformCouponId, long deliveryFee) {
		long totalProductAmount = items.stream().mapToLong(OrderItemCalculation::getProductAmount).sum();
		long totalSellerDiscountAmount = items.stream().mapToLong(OrderItemCalculation::getSellerDiscountAmount).sum();
		long totalPlatformDiscountAmount = items.stream()
			.mapToLong(OrderItemCalculation::getPlatformDiscountAmount)
			.sum();
		return new OrderCalculation(List.copyOf(items), totalProductAmount, totalSellerDiscountAmount,
			totalPlatformDiscountAmount, deliveryFee, platformCouponId);
	}

	public List<String> getProductNames() {
		return items.stream().map(item -> item.getProduct().getName()).toList();
	}

	// 대표 이미지 = 첫 상품의 썸네일
	public String getThumbnailUrl() {
		return items.get(0).getProduct().getThumbnailUrl();
	}

	public long getTotalDiscountAmount() {
		return totalSellerDiscountAmount + totalPlatformDiscountAmount;
	}

	public long getPaymentAmount() {
		return totalProductAmount - getTotalDiscountAmount() + deliveryFee;
	}

}
