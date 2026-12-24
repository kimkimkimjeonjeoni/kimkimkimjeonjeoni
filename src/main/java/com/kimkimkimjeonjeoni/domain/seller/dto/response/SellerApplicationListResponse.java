package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 사업자번호와 비밀번호는 응답에 넣지 않는다
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerApplicationListResponse {

	private final Long sellerId;
	private final String loginId;
	private final String email;
	private final String ownerName;
	private final String ownerPhone;
	private final String businessAddress;
	private final SellerStatus status;
	private final String rejectReason;

	public static SellerApplicationListResponse from(Seller seller) {
		return new SellerApplicationListResponse(
			seller.getId(),
			seller.getLoginId(),
			seller.getEmail(),
			seller.getOwnerName(),
			seller.getOwnerPhone(),
			seller.getBusinessAddress(),
			seller.getStatus(),
			seller.getRejectReason());
	}
}
