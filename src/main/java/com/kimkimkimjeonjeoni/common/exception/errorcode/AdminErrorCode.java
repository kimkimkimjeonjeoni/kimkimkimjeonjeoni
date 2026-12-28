package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AdminErrorCode implements ErrorCode {

	ADMIN_NOT_FOUND("ADMIN-001", "관리자를 찾을 수 없습니다.", 404),
	INACTIVE_ADMIN("ADMIN-002", "비활성화된 관리자 계정입니다.", 403),
	DUPLICATE_LOGIN_ID("ADMIN-003", "이미 존재하는 로그인 아이디입니다.", 409),
	CANNOT_RESET_OWN_PASSWORD("ADMIN-004", "본인의 비밀번호는 초기화할 수 없습니다.", 400),
	CANNOT_UPDATE_OWN_ROLE("ADMIN-005", "본인의 권한은 변경할 수 없습니다.", 400),
	SAME_AS_CURRENT_ROLE("ADMIN-006", "새 권한은 현재 권한과 달라야 합니다.", 400),
	CANNOT_UPDATE_OWN_STATUS("ADMIN-007", "본인의 상태는 변경할 수 없습니다.", 400),
	SAME_AS_CURRENT_STATUS("ADMIN-008", "새 상태는 현재 상태와 달라야 합니다.", 400),
	INVALID_CURRENT_PASSWORD("ADMIN-009", "현재 비밀번호가 올바르지 않습니다.", 400),
	SAME_AS_CURRENT_PASSWORD("ADMIN-010", "새 비밀번호는 현재 비밀번호와 달라야 합니다.", 400),
	CANNOT_UPDATE_ROOT_ADMIN("ADMIN-011", "최고 관리자 계정은 변경할 수 없습니다.", 400);

	private final String code;
	private final String message;
	private final int status;

}
