package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 사업자번호, 비밀번호는 응답에 넣지 않는다
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerMeResponse {

	private final Long sellerId;
	private final String loginId;
	private final String email;
	private final Long brandId;
	private final String brandName;
	private final String ownerName;
	private final String ownerPhone;
	private final String businessAddress;
	private final SellerStatus status;
	private final LocalDateTime approvedAt;

	// brand는 아직 만들지 않았으면 null
	public static SellerMeResponse of(Seller seller, Brand brand) {
		return new SellerMeResponse(seller.getId(), seller.getLoginId(), seller.getEmail(),
			brand == null ? null : brand.getId(), brand == null ? null : brand.getName(),
			seller.getOwnerName(), seller.getOwnerPhone(), seller.getBusinessAddress(), seller.getStatus(),
			seller.getApprovedAt());
	}
}
