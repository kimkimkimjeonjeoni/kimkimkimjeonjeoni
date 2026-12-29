package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponIssueResponse {

	private final Long customerCouponId;
	private final Long couponId;
	private final LocalDateTime expiresAt;

	public static CouponIssueResponse from(CustomerCoupon customerCoupon) {
		return new CouponIssueResponse(customerCoupon.getId(), customerCoupon.getCoupon().getId(),
			customerCoupon.getExpiresAt());
	}
}
