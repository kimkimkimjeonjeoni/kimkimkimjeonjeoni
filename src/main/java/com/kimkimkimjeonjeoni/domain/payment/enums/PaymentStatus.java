package com.kimkimkimjeonjeoni.domain.payment.enums;

import java.util.Map;
import java.util.Set;

/**
 *
 * 결제 상태
 * READY -> PAID -> PARTIALLY_CANCELLED
 * -> FAILED		-> CANCELLED
 * <p>
 * <p>
 * FAILED -> READY (재결제 시 READY로 복귀)
 */
public enum PaymentStatus {
	READY,
	PAID,
	PARTIALLY_CANCELLED,
	CANCELLED,
	FAILED;

	private static final Map<PaymentStatus, Set<PaymentStatus>> NEXT = Map.of(
		READY, Set.of(PAID, FAILED),
		FAILED, Set.of(READY),
		PAID, Set.of(PARTIALLY_CANCELLED, CANCELLED),
		PARTIALLY_CANCELLED, Set.of(PARTIALLY_CANCELLED, CANCELLED)
	);

	public boolean canTransitionTo(PaymentStatus next) {
		return NEXT.getOrDefault(this, Set.of()).contains(next);
	}

}
