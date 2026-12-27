package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerSignupResponse {

	private final Long sellerId;
	private final SellerStatus status;

	public static SellerSignupResponse from(Seller seller) {
		return new SellerSignupResponse(seller.getId(), seller.getStatus());
	}
}
