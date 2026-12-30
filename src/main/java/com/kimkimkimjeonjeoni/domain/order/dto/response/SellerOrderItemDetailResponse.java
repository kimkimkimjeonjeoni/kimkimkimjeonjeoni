package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemWithOrder;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@JsonPropertyOrder({"orderItemId", "orderId", "orderNumber", "orderedAt", "product", "quantity", "remainingQuantity",
	"productAmount", "sellerDiscountAmount", "platformDiscountAmount", "paymentAmount", "status",
	"delivery", "deliveredAt", "confirmedAt"})
public class SellerOrderItemDetailResponse {

	private final Long orderItemId;
	private final Long orderId;
	private final String orderNumber;
	private final LocalDateTime orderedAt;

	private final OrderProductResponse product;
	private final int quantity;
	private final int remainingQuantity;

	private final long productAmount;
	private final long sellerDiscountAmount;
	private final long platformDiscountAmount;
	private final long paymentAmount;

	private final OrderItemStatus status;
	private final OrderDeliveryResponse delivery;
	private final LocalDateTime deliveredAt;
	private final LocalDateTime confirmedAt;

	public static SellerOrderItemDetailResponse from(OrderItemWithOrder row) {
		OrderItem item = row.getOrderItem();
		Order order = row.getOrder();
		return new SellerOrderItemDetailResponse(
			item.getId(),
			order.getId(),
			order.getOrderNumber(),
			order.getCreatedAt(),
			OrderProductResponse.from(item.getProduct()),
			item.getQuantity(),
			item.getRemainingQuantity(),
			item.getProductAmount(),
			item.getSellerDiscountAmount(),
			item.getPlatformDiscountAmount(),
			item.getPaymentAmount(),
			item.getStatus(),
			OrderDeliveryResponse.from(order.getDeliveryInfo()),
			item.getDeliveredAt(),
			item.getConfirmedAt());
	}
}
