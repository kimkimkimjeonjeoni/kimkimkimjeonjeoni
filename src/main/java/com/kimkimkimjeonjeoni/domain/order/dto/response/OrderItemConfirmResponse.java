package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItemConfirmResponse {
	private final Long orderItemId;
	private final OrderItemStatus status;
	private final LocalDateTime confirmedAt;

	public static OrderItemConfirmResponse from(OrderItem item) {
		return new OrderItemConfirmResponse(
			item.getId(),
			item.getStatus(),
			item.getConfirmedAt());
	}
}
