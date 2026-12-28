package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerSuspendResponse {

	private final Long sellerId;
	private final SellerStatus status;
	private final String suspendReason;

	public static SellerSuspendResponse from(Seller seller) {
		return new SellerSuspendResponse(seller.getId(), seller.getStatus(), seller.getSuspendReason());
	}
}
