package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminRoleUpdateResponse {

	private final Long adminId;

	private final AdminRole role;

	public static AdminRoleUpdateResponse from(Admin admin) {
		return new AdminRoleUpdateResponse(
			admin.getId(),
			admin.getRole());
	}
}
