package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.util.List;

import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderPreviewResponse {

	private final String deliveryAddress;
	private final List<OrderPreviewItemResponse> items;

	private final long totalProductAmount;
	private final long totalSellerDiscountAmount;
	private final long totalPlatformDiscountAmount;
	private final long deliveryFee;
	private final long paymentAmount;

	public static OrderPreviewResponse of(OrderCalculation calculation, String deliveryAddress) {
		return new OrderPreviewResponse(
			deliveryAddress,
			calculation.getItems().stream().map(OrderPreviewItemResponse::from).toList(),
			calculation.getTotalProductAmount(),
			calculation.getTotalSellerDiscountAmount(),
			calculation.getTotalPlatformDiscountAmount(),
			calculation.getDeliveryFee(),
			calculation.getPaymentAmount());
	}
}
