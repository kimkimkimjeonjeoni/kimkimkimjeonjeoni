package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerCouponEventListResponse {

	private final Long couponEventId;
	private final String name;
	private final LocalDateTime openAt;
	private final Long couponId;
	private final String couponName;
	private final CouponDiscountType discountType;
	private final BigDecimal discountValue;
	private final BigDecimal maxDiscountAmount;
	private final BigDecimal minOrderAmount;
	private final LocalDateTime issueEndAt;
	private final int remainingQuantity;

	public static CustomerCouponEventListResponse from(CouponEvent couponEvent) {
		Coupon coupon = couponEvent.getCoupon();
		return new CustomerCouponEventListResponse(
			couponEvent.getId(),
			couponEvent.getName(),
			couponEvent.getOpenAt(),
			coupon.getId(),
			coupon.getName(),
			coupon.getDiscountType(),
			coupon.getDiscountValue(),
			coupon.getMaxDiscountAmount(),
			coupon.getMinOrderAmount(),
			coupon.getIssueEndAt(),
			coupon.getTotalQuantity() - coupon.getIssuedQuantity());
	}
}
