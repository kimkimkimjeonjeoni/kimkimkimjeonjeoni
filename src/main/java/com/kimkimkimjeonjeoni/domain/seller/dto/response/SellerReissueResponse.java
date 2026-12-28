package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class SellerReissueResponse {

	private final String accessToken;

	private final String refreshToken;

	public static SellerReissueResponse from(String accessToken, String refreshToken) {
		return new SellerReissueResponse(
			accessToken,
			refreshToken
		);
	}
}
