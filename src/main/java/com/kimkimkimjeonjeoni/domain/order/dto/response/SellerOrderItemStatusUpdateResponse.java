package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerOrderItemStatusUpdateResponse {
	private final Long orderItemId;
	private final OrderItemStatus status;
	private final LocalDateTime deliveredAt;

	public static SellerOrderItemStatusUpdateResponse from(OrderItem orderItem) {
		return new SellerOrderItemStatusUpdateResponse(
			orderItem.getId(),
			orderItem.getStatus(),
			orderItem.getDeliveredAt()
		);
	}
}
