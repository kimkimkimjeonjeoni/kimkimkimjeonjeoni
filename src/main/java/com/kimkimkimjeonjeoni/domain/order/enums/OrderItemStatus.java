package com.kimkimkimjeonjeoni.domain.order.enums;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * ORDERED -> PREPARING -> DELIVERING -> DELIVERED -> CONFIRMED/RETURNED
 * |_ CANCELLED
 * <p>
 * <p>
 * - ORDERED -> CANCELLED : 배송 준비 전 취소 (즉시 환불)
 * - DELIVERED -> RETURNED : 반품 클레임 완료
 * - DELIVERED -> CONFIRMED : 회원이 구매 확정 (직접/배송 완료 7일 후 자동)
 * - 종료 상태 : CANCELLED, CONFIRMED, RETURNED
 */

@Getter
@RequiredArgsConstructor
public enum OrderItemStatus {
	ORDERED("주문 접수"),
	PREPARING("배송 준비"),
	DELIVERING("배송 중"),
	DELIVERED("배송 완료"),
	CONFIRMED("구매 확정"),
	CANCELLED("취소"),
	RETURNED("반품");

	private final String description;

	public static final Set<OrderItemStatus> IN_PROGRESS_STATUSES = EnumSet.of(ORDERED, PREPARING, DELIVERING);

	private static final Map<OrderItemStatus, Set<OrderItemStatus>> NEXT = Map.of(
		ORDERED, Set.of(PREPARING, CANCELLED),
		PREPARING, Set.of(DELIVERING),
		DELIVERING, Set.of(DELIVERED),
		DELIVERED, Set.of(CONFIRMED, RETURNED));

	public boolean canTransitionTo(OrderItemStatus next) {
		return NEXT.getOrDefault(this, Set.of()).contains(next);
	}

	public boolean isFinished() {
		return this == CONFIRMED || this == CANCELLED || this == RETURNED;
	}

	public boolean isShippingStatus() {
		return this == PREPARING || this == DELIVERING || this == DELIVERED;
	}
}
