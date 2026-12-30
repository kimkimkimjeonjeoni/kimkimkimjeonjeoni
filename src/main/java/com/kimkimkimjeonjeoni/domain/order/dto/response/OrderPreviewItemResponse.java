package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponOptions;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTarget;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"cartItemId", "product", "quantity", "timeSale", "regularAmount", "productAmount",
	"sellerCouponId", "sellerDiscountAmount", "platformDiscountAmount", "sellerCouponOptions"})
public class OrderPreviewItemResponse {
	private final Long cartItemId;
	private final OrderProductResponse product;
	private final int quantity;
	private final boolean timeSale;
	private final Long regularAmount;
	private final long productAmount;
	private final Long sellerCouponId;
	private final long sellerDiscountAmount;
	private final long platformDiscountAmount;
	private final List<OrderCouponOptionResponse> sellerCouponOptions;

	public static OrderPreviewItemResponse of(OrderItemCalculation item, OrderTarget target,
		OrderCouponOptions couponOptions) {
		return new OrderPreviewItemResponse(
			item.getCartItem().getCartItemId(),
			OrderProductResponse.from(item.getProduct()),
			item.getQuantity(),
			item.isTimeSale(),
			calculateRegularAmount(item, target),
			item.getProductAmount(),
			item.getSellerCouponId(),
			item.getSellerDiscountAmount(),
			item.getPlatformDiscountAmount(),
			couponOptions.getSellerOptions(item.getCartItem().getCartItemId()));
	}

	// 정가 기준 금액
	private static Long calculateRegularAmount(OrderItemCalculation item, OrderTarget target) {
		Long regularPrice = target.getRegularPrice(item.getProduct().getProductId());
		return regularPrice == null ? null : Math.multiplyExact(regularPrice, (long)item.getQuantity());
	}
}
