package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminGetResponse {

	private final Long adminId;
	private final String loginId;
	private final String name;
	private final String email;
	private final String phone;
	private final AdminRole role;

	public static AdminGetResponse from(Admin admin) {
		return new AdminGetResponse(
			admin.getId(),
			admin.getLoginId(),
			admin.getName(),
			admin.getEmail(),
			admin.getPhone(),
			admin.getRole());
	}

}
