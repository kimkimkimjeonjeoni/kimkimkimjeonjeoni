package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"orderId", "orderNumber", "orderedAt", "status", "delivery", "items", "totalProductAmount",
	"totalSellerDiscountAmount", "totalPlatformDiscountAmount", "deliveryFee", "paymentAmount", "paymentMethod",
	"paymentStatus", "paidAt", "refundedAmount"})
public class OrderDetailResponse {

	private final Long orderId;
	private final String orderNumber;
	private final LocalDateTime orderedAt;
	private final OrderStatus status;

	private final OrderDeliveryResponse delivery;

	private final List<OrderDetailItemResponse> items;

	private final long totalProductAmount;
	private final long totalSellerDiscountAmount;
	private final long totalPlatformDiscountAmount;
	private final long deliveryFee;
	private final long paymentAmount;

	private final String paymentMethod;
	private final PaymentStatus paymentStatus;
	private final LocalDateTime paidAt;
	private final long refundedAmount;

	public static OrderDetailResponse of(Order order, List<OrderItem> orderItems, Payment payment,
		Set<Long> activeClaimOrderItemIds, LocalDateTime now) {
		return new OrderDetailResponse(
			order.getId(),
			order.getOrderNumber(),
			order.getCreatedAt(),
			order.getStatus(),
			OrderDeliveryResponse.from(order.getDeliveryInfo()),
			orderItems.stream()
				.map(item -> OrderDetailItemResponse.of(item, order, activeClaimOrderItemIds.contains(item.getId()),
					now))
				.toList(),
			order.getTotalProductAmount(),
			order.getTotalSellerDiscountAmount(),
			order.getTotalPlatformDiscountAmount(),
			order.getDeliveryFee(),
			order.getPaymentAmount(),
			payment.getMethod(),
			payment.getStatus(),
			payment.getPaidAt(),
			payment.getCancelledAmount());
	}

}
