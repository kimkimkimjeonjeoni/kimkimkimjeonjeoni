package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminStatusUpdateResponse {

	private final Long adminId;

	private final AdminStatus status;

	public static AdminStatusUpdateResponse from(Admin admin) {
		return new AdminStatusUpdateResponse(
			admin.getId(),
			admin.getStatus());
	}
}
