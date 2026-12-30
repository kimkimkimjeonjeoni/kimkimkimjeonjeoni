package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"orderItemId", "quantity", "remainingQuantity", "productAmount", "discountAmount", "paymentAmount",
	"status", "product", "cancellable", "returnable", "confirmable"})
public class OrderDetailItemResponse {

	private final Long orderItemId;

	private final OrderProductResponse product;

	private final int quantity;
	private final int remainingQuantity;

	private final long productAmount;
	private final long discountAmount;
	private final long paymentAmount;
	private final OrderItemStatus status;

	private final boolean cancellable;
	private final boolean returnable;
	private final boolean confirmable;

	public static OrderDetailItemResponse of(OrderItem item, Order order, boolean hasActiveClaim,
		LocalDateTime now) {
		boolean claimable = !hasActiveClaim && item.getRemainingQuantity() > 0;
		return new OrderDetailItemResponse(
			item.getId(),
			OrderProductResponse.from(item.getProduct()),
			item.getQuantity(),
			item.getRemainingQuantity(),
			item.getProductAmount(),
			item.getDiscountAmount(),
			item.getPaymentAmount(),
			item.getStatus(),
			claimable && order.isPaid() && item.isCancellable(),
			claimable && item.isReturnable(now),
			!hasActiveClaim && item.isConfirmable());
	}
}
