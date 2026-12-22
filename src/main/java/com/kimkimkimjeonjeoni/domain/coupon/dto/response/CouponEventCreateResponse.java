package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponEventCreateResponse {

	private final Long couponEventId;

	public static CouponEventCreateResponse from(CouponEvent couponEvent) {
		return new CouponEventCreateResponse(couponEvent.getId());
	}
}
