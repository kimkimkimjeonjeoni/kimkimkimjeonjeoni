package com.kimkimkimjeonjeoni.domain.admin.dto.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class AdminTokenReissueResponse {

	private final String accessToken;
	private final String refreshToken;

	public static AdminTokenReissueResponse from(String accessToken, String refreshToken) {
		return new AdminTokenReissueResponse(
			accessToken,
			refreshToken);
	}
}
