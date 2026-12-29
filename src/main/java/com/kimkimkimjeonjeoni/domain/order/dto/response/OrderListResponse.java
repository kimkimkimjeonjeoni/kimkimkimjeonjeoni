package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderListResponse {
	private final Long orderId;
	private final String orderNumber;
	private final LocalDateTime orderedAt;
	private final String orderName;
	private final String thumbnailUrl;
	private final long paymentAmount;
	private final OrderStatus status;

	public static OrderListResponse from(Order order) {
		return new OrderListResponse(
			order.getId(),
			order.getOrderNumber(),
			order.getCreatedAt(),
			order.getOrderName(),
			order.getThumbnailUrl(),
			order.getPaymentAmount(),
			order.getStatus());
	}
}
