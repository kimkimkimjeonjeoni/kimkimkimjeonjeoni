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
public class CouponDetailResponse {

	private final Long couponId;
	private final String name;
	private final CouponDiscountType discountType;
	private final BigDecimal discountValue;
	private final BigDecimal maxDiscountAmount;
	private final BigDecimal minOrderAmount;
	private final int totalQuantity;
	private final int issuedQuantity;
	private final LocalDateTime issueStartAt;
	private final LocalDateTime issueEndAt;
	private final LocalDateTime validStartAt;
	private final LocalDateTime validEndAt;
	private final boolean stackable;
	private final CouponStatus status;

	public static CouponDetailResponse from(Coupon coupon) {
		return new CouponDetailResponse(coupon.getId(), coupon.getName(), coupon.getDiscountType(),
			coupon.getDiscountValue(), coupon.getMaxDiscountAmount(), coupon.getMinOrderAmount(),
			coupon.getTotalQuantity(), coupon.getIssuedQuantity(), coupon.getIssueStartAt(), coupon.getIssueEndAt(),
			coupon.getValidStartAt(), coupon.getValidEndAt(), coupon.isStackable(), coupon.getStatus());
	}
}
