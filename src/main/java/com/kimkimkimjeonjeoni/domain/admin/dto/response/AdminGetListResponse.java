package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminGetListResponse {

	private final Long adminId;

	private final String loginId;

	private final String name;

	private final AdminRole role;

	private final AdminStatus status;

	private final LocalDateTime createdAt;

	public static AdminGetListResponse from(Admin admin) {
		return new AdminGetListResponse(
			admin.getId(),
			admin.getLoginId(),
			admin.getName(),
			admin.getRole(),
			admin.getStatus(),
			admin.getCreatedAt());
	}
}
