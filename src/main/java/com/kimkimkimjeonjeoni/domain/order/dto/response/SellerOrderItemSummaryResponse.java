package com.kimkimkimjeonjeoni.domain.order.dto.response;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemStatusCount;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"orderedCount", "preparingCount", "deliveringCount", "deliveredCount", "confirmedCount",
	"cancelledCount", "returnedCount"})
public class SellerOrderItemSummaryResponse {

	private final long orderedCount;      // 주문 접수
	private final long preparingCount;    // 배송 준비
	private final long deliveringCount;   // 배송 중
	private final long deliveredCount;    // 배송 완료
	private final long confirmedCount;    // 구매 확정
	private final long cancelledCount;    // 취소
	private final long returnedCount;     // 반품

	public static SellerOrderItemSummaryResponse from(List<OrderItemStatusCount> rows) {
		Map<OrderItemStatus, Long> counts = rows.stream()
			.collect(Collectors.toMap(OrderItemStatusCount::getStatus, OrderItemStatusCount::getCount));
		return new SellerOrderItemSummaryResponse(
			counts.getOrDefault(OrderItemStatus.ORDERED, 0L),
			counts.getOrDefault(OrderItemStatus.PREPARING, 0L),
			counts.getOrDefault(OrderItemStatus.DELIVERING, 0L),
			counts.getOrDefault(OrderItemStatus.DELIVERED, 0L),
			counts.getOrDefault(OrderItemStatus.CONFIRMED, 0L),
			counts.getOrDefault(OrderItemStatus.CANCELLED, 0L),
			counts.getOrDefault(OrderItemStatus.RETURNED, 0L)
		);
	}
}
