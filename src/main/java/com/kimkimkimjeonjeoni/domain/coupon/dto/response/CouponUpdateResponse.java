package com.kimkimkimjeonjeoni.domain.coupon.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponUpdateResponse {

	private final Long couponId;
	private final String name;
	private final int totalQuantity;
	private final int issuedQuantity;
	private final LocalDateTime issueEndAt;
	private final LocalDateTime validEndAt;
	private final CouponStatus status;

	public static CouponUpdateResponse from(Coupon coupon) {
		return new CouponUpdateResponse(coupon.getId(), coupon.getName(), coupon.getTotalQuantity(),
			coupon.getIssuedQuantity(), coupon.getIssueEndAt(), coupon.getValidEndAt(), coupon.getStatus());
	}
}
