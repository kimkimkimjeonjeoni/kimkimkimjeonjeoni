package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"nickname", "email", "phone", "deliveryAddress", "items", "totalProductAmount",
	"totalSellerDiscountAmount", "totalPlatformDiscountAmount", "deliveryFee", "paymentAmount"})
public class OrderPreviewResponse {

	private final String nickname;
	private final String email;
	private final String phone;
	private final String deliveryAddress;

	private final List<OrderPreviewItemResponse> items;

	private final long totalProductAmount;
	private final long totalSellerDiscountAmount;
	private final long totalPlatformDiscountAmount;
	private final long deliveryFee;
	private final long paymentAmount;

	private final List<Long> excludedCartItemIds;

	public static OrderPreviewResponse of(OrderCalculation calculation, CustomerOrderInfo customer,
		List<Long> excludedCartItemIds) {
		return new OrderPreviewResponse(
			customer.getNickname(),
			customer.getEmail(),
			customer.getPhone(),
			customer.getAddress(),
			calculation.getItems().stream().map(OrderPreviewItemResponse::from).toList(),
			calculation.getTotalProductAmount(),
			calculation.getTotalSellerDiscountAmount(),
			calculation.getTotalPlatformDiscountAmount(),
			calculation.getDeliveryFee(),
			calculation.getPaymentAmount(),
			excludedCartItemIds);
	}
}
