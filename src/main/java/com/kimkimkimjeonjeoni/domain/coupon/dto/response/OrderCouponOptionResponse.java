package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.coupon.dto.info.CouponOrderInfo;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"customerCouponId", "couponName", "discountAmount", "usable", "unusableReason"})
public class OrderCouponOptionResponse {

	private final Long customerCouponId;
	private final String couponName;
	private final long discountAmount;
	private final boolean usable;
	private final String unusableReason;

	public static OrderCouponOptionResponse createUsableOption(CouponOrderInfo coupon, long discountAmount) {
		return new OrderCouponOptionResponse(coupon.getCustomerCouponId(), coupon.getCouponName(), discountAmount,
			true, null);
	}

	public static OrderCouponOptionResponse createUnusableOption(CouponOrderInfo coupon, String reason) {
		return new OrderCouponOptionResponse(coupon.getCustomerCouponId(), coupon.getCouponName(), 0, false, reason);
	}

}
