package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminCreateResponse {

	private final Long adminId;

	private final String loginId;

	private final AdminRole role;

	private final AdminStatus status;

	public static AdminCreateResponse from(Admin admin) {
		return new AdminCreateResponse(
			admin.getId(),
			admin.getLoginId(),
			admin.getRole(),
			admin.getStatus());
	}
}
