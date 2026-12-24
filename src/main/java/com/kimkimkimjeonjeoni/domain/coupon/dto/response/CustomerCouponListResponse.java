package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CustomerCouponListResponse {

	private final Long customerCouponId;
	private final Long couponId;
	private final String couponName;
	private final CouponDiscountType discountType;
	private final BigDecimal discountValue;
	private final BigDecimal maxDiscountAmount;
	private final BigDecimal minOrderAmount;
	private final CustomerCouponStatus status;
	private final LocalDateTime issuedAt;
	private final LocalDateTime expiresAt;
	private final LocalDateTime usedAt;

	public static CustomerCouponListResponse from(CustomerCoupon customerCoupon) {
		Coupon coupon = customerCoupon.getCoupon();
		return new CustomerCouponListResponse(
			customerCoupon.getId(),
			coupon.getId(),
			coupon.getName(),
			coupon.getDiscountType(),
			coupon.getDiscountValue(),
			coupon.getMaxDiscountAmount(),
			coupon.getMinOrderAmount(),
			customerCoupon.getStatus(),
			customerCoupon.getIssuedAt(),
			customerCoupon.getExpiresAt(),
			customerCoupon.getUsedAt());
	}
}
