package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 셀러 정지 해제 결과
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerUnsuspendResponse {

	private final Long sellerId;
	private final SellerStatus status;

	public static SellerUnsuspendResponse from(Seller seller) {
		return new SellerUnsuspendResponse(seller.getId(), seller.getStatus());
	}
}
