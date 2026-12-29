package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponCreateResponse {

	private final Long couponId;

	public static CouponCreateResponse from(Coupon coupon) {
		return new CouponCreateResponse(coupon.getId());
	}
}
