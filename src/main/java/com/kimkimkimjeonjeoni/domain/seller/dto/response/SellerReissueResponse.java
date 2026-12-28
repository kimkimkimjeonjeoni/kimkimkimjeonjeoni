package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerReissueResponse {

	private final String accessToken;

	private final String refreshToken;

	public static SellerReissueResponse from(String accessToken, String refreshToken) {
		return new SellerReissueResponse(
			accessToken,
			refreshToken);
	}
}
