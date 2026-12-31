package com.kimkimkimjeonjeoni.common.event;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 관리자 계정 상태 변경 이벤트 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminDeactivatedEvent {
	private final Long adminId;

	public static AdminDeactivatedEvent from(Long adminId) {
		return new AdminDeactivatedEvent(adminId);
	}
}
