package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminRole;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class AdminLoginResponse {

	// 속성
	private final String accessToken;
	private final String refreshToken;
	private final Long adminId;
	private final String name;
	private final AdminRole role;

	// 생성자

	// 기능
	public static AdminLoginResponse of(Admin admin, String accessToken, String refreshToken) {
		return new AdminLoginResponse(
			accessToken,
			refreshToken,
			admin.getId(),
			admin.getName(),
			admin.getRole());

	}
}
