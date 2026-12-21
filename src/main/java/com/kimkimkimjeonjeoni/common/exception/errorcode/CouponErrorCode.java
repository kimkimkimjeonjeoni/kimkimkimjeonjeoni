package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CouponErrorCode implements ErrorCode {

	COUPON_STOPPED("COUPON-001", "발급이 중지된 쿠폰입니다.", 400),
	COUPON_NOT_OPENED("COUPON-002", "아직 발급 시간이 아닙니다.", 400),
	COUPON_SOLD_OUT("COUPON-003", "쿠폰이 모두 소진되었습니다.", 409),
	COUPON_ALREADY_USED("COUPON-004", "이미 사용한 쿠폰입니다.", 409),
	COUPON_EXPIRED("COUPON-005", "유효기간이 지난 쿠폰입니다.", 400);

	private final String code;
	private final String message;
	private final int status;
}
