package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerApproveResponse {

	private final Long sellerId;
	private final SellerStatus status;
	private final LocalDateTime approvedAt;

	public static SellerApproveResponse from(Seller seller) {
		return new SellerApproveResponse(seller.getId(), seller.getStatus(), seller.getApprovedAt());
	}
}
