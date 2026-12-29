package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class BrandCouponListResponse {

	private final Long couponId;
	private final String name;
	private final CouponDiscountType discountType;
	private final BigDecimal discountValue;
	private final BigDecimal maxDiscountAmount;
	private final BigDecimal minOrderAmount;
	private final LocalDateTime validEndAt;
	private final int remainingQuantity;

	public static BrandCouponListResponse from(Coupon coupon) {
		return new BrandCouponListResponse(
			coupon.getId(),
			coupon.getName(),
			coupon.getDiscountType(),
			coupon.getDiscountValue(),
			coupon.getMaxDiscountAmount(),
			coupon.getMinOrderAmount(),
			coupon.getValidEndAt(),
			coupon.getTotalQuantity() - coupon.getIssuedQuantity());
	}
}
