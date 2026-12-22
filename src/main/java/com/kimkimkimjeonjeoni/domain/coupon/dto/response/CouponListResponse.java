package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponListResponse {

	private final Long couponId;
	private final String name;
	private final CouponDiscountType discountType;
	private final BigDecimal discountValue;
	private final BigDecimal minOrderAmount;
	private final LocalDateTime validStartAt;
	private final LocalDateTime validEndAt;
	private final int totalQuantity;
	private final int issuedQuantity;
	private final CouponStatus status;

	public static CouponListResponse from(Coupon coupon) {
		return new CouponListResponse(
			coupon.getId(),
			coupon.getName(),
			coupon.getDiscountType(),
			coupon.getDiscountValue(),
			coupon.getMinOrderAmount(),
			coupon.getValidStartAt(),
			coupon.getValidEndAt(),
			coupon.getTotalQuantity(),
			coupon.getIssuedQuantity(),
			coupon.getStatus());
	}
}
