package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponStatusUpdateResponse {

	private final Long couponId;
	private final CouponStatus status;

	public static CouponStatusUpdateResponse from(Coupon coupon) {
		return new CouponStatusUpdateResponse(coupon.getId(), coupon.getStatus());
	}
}
