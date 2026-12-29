package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.OrderCouponOptionResponse;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponOptions;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"cartItemId", "product", "quantity", "productAmount", "sellerCouponId",
	"sellerDiscountAmount", "platformDiscountAmount", "sellerCouponOptions"})
public class OrderPreviewItemResponse {
	private final Long cartItemId;
	private final OrderProductResponse product;
	private final int quantity;
	private final long productAmount;
	private final Long sellerCouponId;
	private final long sellerDiscountAmount;
	private final long platformDiscountAmount;
	private final List<OrderCouponOptionResponse> sellerCouponOptions;

	public static OrderPreviewItemResponse of(OrderItemCalculation item, OrderCouponOptions couponOptions) {
		return new OrderPreviewItemResponse(
			item.getCartItem().getCartItemId(),
			OrderProductResponse.from(item.getProduct()),
			item.getQuantity(),
			item.getProductAmount(),
			item.getSellerCouponId(),
			item.getSellerDiscountAmount(),
			item.getPlatformDiscountAmount(),
			couponOptions.getSellerOptions(item.getCartItem().getCartItemId()));
	}
}
