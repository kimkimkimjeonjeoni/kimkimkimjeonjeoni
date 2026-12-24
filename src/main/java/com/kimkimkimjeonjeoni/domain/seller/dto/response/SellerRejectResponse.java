package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerRejectResponse {

	private final Long sellerId;
	private final SellerStatus status;
	private final String rejectReason;

	public static SellerRejectResponse from(Seller seller) {
		return new SellerRejectResponse(seller.getId(), seller.getStatus(), seller.getRejectReason());
	}
}
