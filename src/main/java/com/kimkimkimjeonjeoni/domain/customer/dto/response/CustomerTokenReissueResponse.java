package com.kimkimkimjeonjeoni.domain.customer.dto.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class CustomerTokenReissueResponse {
	private final String accessToken;
	private final String refreshToken;

	public static CustomerTokenReissueResponse from(String accessToken, String refreshToken) {
		return new CustomerTokenReissueResponse(
			accessToken,
			refreshToken);
	}
}
