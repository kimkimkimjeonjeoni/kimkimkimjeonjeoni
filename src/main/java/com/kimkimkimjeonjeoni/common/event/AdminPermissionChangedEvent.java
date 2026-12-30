package com.kimkimkimjeonjeoni.common.event;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 관리자 인가 변경 이벤트 */
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminPermissionChangedEvent {
	private final Long adminId;

	public static AdminPermissionChangedEvent from(Long adminId) {
		return new AdminPermissionChangedEvent(adminId);
	}
}
