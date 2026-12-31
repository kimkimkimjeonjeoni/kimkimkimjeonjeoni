package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerPasswordVerifyResponse {

	private final String resetToken;
	// 토큰 유효 시간 (초)
	private final long expiresIn;

	public static SellerPasswordVerifyResponse of(String resetToken, long expiresIn) {
		return new SellerPasswordVerifyResponse(resetToken, expiresIn);
	}
}
