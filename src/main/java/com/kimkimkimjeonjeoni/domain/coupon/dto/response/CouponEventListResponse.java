package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponEventListResponse {

	private final Long couponEventId;
	private final String name;
	private final LocalDateTime openAt;
	private final Long couponId;
	private final String couponName;
	private final int totalQuantity;
	private final int issuedQuantity;

	public static CouponEventListResponse from(CouponEvent couponEvent) {
		Coupon coupon = couponEvent.getCoupon();
		return new CouponEventListResponse(
			couponEvent.getId(),
			couponEvent.getName(),
			couponEvent.getOpenAt(),
			coupon.getId(),
			coupon.getName(),
			coupon.getTotalQuantity(),
			coupon.getIssuedQuantity());
	}
}
