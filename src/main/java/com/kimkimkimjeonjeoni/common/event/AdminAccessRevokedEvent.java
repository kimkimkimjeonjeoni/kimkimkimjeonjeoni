package com.kimkimkimjeonjeoni.common.event;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 관리자 접근 회수 이벤트 (담당 해제 등) */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminAccessRevokedEvent {
	private final Long adminId;

	public static AdminAccessRevokedEvent from(Long adminId) {
		return new AdminAccessRevokedEvent(adminId);
	}
}
