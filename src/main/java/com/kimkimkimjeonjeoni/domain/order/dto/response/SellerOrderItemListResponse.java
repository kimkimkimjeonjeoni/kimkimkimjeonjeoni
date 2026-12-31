package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemWithOrder;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"orderItemId", "orderId", "orderNumber", "orderedAt", "product", "quantity", "remainingQuantity",
	"paymentAmount", "status", "receiverName"})
public class SellerOrderItemListResponse {
	private final Long orderItemId;
	private final Long orderId;
	private final String orderNumber;
	private final LocalDateTime orderedAt;
	private final OrderProductResponse product;
	private final int quantity;
	private final int remainingQuantity;
	private final long paymentAmount;
	private final OrderItemStatus status;
	private final String receiverName;

	public static SellerOrderItemListResponse from(OrderItemWithOrder row) {
		OrderItem item = row.getOrderItem();
		Order order = row.getOrder();
		return new SellerOrderItemListResponse(
			item.getId(),
			order.getId(),
			order.getOrderNumber(),
			order.getCreatedAt(),
			OrderProductResponse.from(item.getProduct()),
			item.getQuantity(),
			item.getRemainingQuantity(),
			item.getPaymentAmount(),
			item.getStatus(),
			order.getDeliveryInfo().getReceiverName());
	}
}
