package com.kimkimkimjeonjeoni.domain.order.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"cartItemId", "product", "quantity", "productAmount", "sellerCouponId",
	"sellerDiscountAmount", "platformDiscountAmount"})
public class OrderPreviewItemResponse {
	private final Long cartItemId;
	private final OrderProductResponse product;
	private final int quantity;
	private final long productAmount;
	private final Long sellerCouponId;
	private final long sellerDiscountAmount;
	private final long platformDiscountAmount;

	public static OrderPreviewItemResponse from(OrderItemCalculation item) {
		return new OrderPreviewItemResponse(
			item.getCartItem().getCartItemId(),
			OrderProductResponse.from(item.getProduct()),
			item.getQuantity(),
			item.getProductAmount(),
			item.getSellerCouponId(),
			item.getSellerDiscountAmount(),
			item.getPlatformDiscountAmount());
	}
}
