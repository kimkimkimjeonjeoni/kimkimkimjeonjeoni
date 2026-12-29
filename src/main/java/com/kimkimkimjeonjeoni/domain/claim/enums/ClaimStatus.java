package com.kimkimkimjeonjeoni.domain.claim.enums;

import java.util.Map;
import java.util.Set;

/**
 * 클레임 상태
 * REQUESTED -> APPROVED -> PICKING_UP -> INSPECTING -> COMPLETED
 * <p>
 * - REQUESTED -> COMPLETED  : 취소(CANCEL)는 요청 즉시 완료
 * - REQUESTED -> WITHDRAWN  : 회원이 셀러 처리 전 철회
 * - REQUESTED / APPROVED / INSPECTING -> REJECTED : 셀러 거절 (사유 필수)
 * - 종료 상태 : COMPLETED, REJECTED, WITHDRAWN
 */
public enum ClaimStatus {
	REQUESTED,
	APPROVED,
	PICKING_UP,
	INSPECTING,
	COMPLETED,
	REJECTED,
	WITHDRAWN;

	private static final Map<ClaimStatus, Set<ClaimStatus>> NEXT = Map.of(
		REQUESTED, Set.of(APPROVED, REJECTED, WITHDRAWN, COMPLETED),
		APPROVED, Set.of(PICKING_UP, REJECTED),
		PICKING_UP, Set.of(INSPECTING),
		INSPECTING, Set.of(COMPLETED, REJECTED));

	public boolean canTransitionTo(ClaimStatus next) {
		return NEXT.getOrDefault(this, Set.of()).contains(next);
	}

	public boolean isActive() {
		return !isFinished();
	}

	public boolean isFinished() {
		return this == COMPLETED || this == REJECTED || this == WITHDRAWN;
	}
}
