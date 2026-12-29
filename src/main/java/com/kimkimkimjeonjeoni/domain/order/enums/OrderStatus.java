package com.kimkimkimjeonjeoni.domain.order.enums;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 주문 상태
 * PENDING_PAYMENT -> PAID -> COMPLETED / CANCELLED
 * <p>
 * - PENDING_PAYMENT -> CANCELLED : 미결제 30분 경과 자동 취소
 * - PAID -> CANCELLED : 모든 상품 취소/반품된 경우
 * - PAID -> COMPLETED : 모든 상품 확정/종료된 경우
 */

@Getter
@RequiredArgsConstructor
public enum OrderStatus {
	PENDING_PAYMENT("결제 대기"),
	PAID("결제 완료"),
	COMPLETED("주문 완료"),
	CANCELLED("주문 취소");

	private final String description;

	public static final Set<OrderStatus> PAID_STATUSES = EnumSet.of(PAID, COMPLETED);

	private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
		PENDING_PAYMENT, Set.of(PAID, CANCELLED),
		PAID, Set.of(COMPLETED, CANCELLED));

	public boolean canTransitionTo(OrderStatus next) {
		return NEXT.getOrDefault(this, Set.of()).contains(next);
	}
}
