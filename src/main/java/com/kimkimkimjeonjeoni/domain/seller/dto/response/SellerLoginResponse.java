package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerLoginResponse {

	// 속성
	private final String accessToken;
	private final String refreshToken;
	private final Long sellerId;
	private final String ownerName;

	// 기능
	public static SellerLoginResponse from(Seller seller, String accessToken, String refreshToken) {
		return new SellerLoginResponse(
			accessToken,
			refreshToken,
			seller.getId(),
			seller.getOwnerName());
	}
}
