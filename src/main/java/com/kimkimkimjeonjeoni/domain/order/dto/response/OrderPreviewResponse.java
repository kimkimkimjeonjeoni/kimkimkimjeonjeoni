package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponOptions;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTarget;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"email", "delivery", "items", "platformCouponId", "platformCouponOptions",
	"totalProductAmount", "totalSellerDiscountAmount", "totalPlatformDiscountAmount", "deliveryFee",
	"paymentAmount"})
public class OrderPreviewResponse {

	private final String email;
	private final OrderDeliveryResponse delivery;

	private final List<OrderPreviewItemResponse> items;

	private final Long platformCouponId;
	private final List<OrderCouponOptionResponse> platformCouponOptions;

	private final long totalProductAmount;
	private final long totalSellerDiscountAmount;
	private final long totalPlatformDiscountAmount;
	private final long deliveryFee;
	private final long paymentAmount;

	private final List<Long> excludedCartItemIds;

	public static OrderPreviewResponse of(OrderCalculation calculation, CustomerOrderInfo customer,
		OrderTarget target, OrderCouponOptions couponOptions) {
		return new OrderPreviewResponse(
			customer.getEmail(),
			OrderDeliveryResponse.from(customer),
			calculation.getItems()
				.stream()
				.map(item -> OrderPreviewItemResponse.of(item, target, couponOptions))
				.toList(),
			calculation.getPlatformCouponId(),
			couponOptions.getPlatformOptions(),
			calculation.getTotalProductAmount(),
			calculation.getTotalSellerDiscountAmount(),
			calculation.getTotalPlatformDiscountAmount(),
			calculation.getDeliveryFee(),
			calculation.getPaymentAmount(),
			target.getExcludedCartItemIds());
	}
}
