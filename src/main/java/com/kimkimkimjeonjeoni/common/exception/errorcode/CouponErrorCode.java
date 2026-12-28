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
	COUPON_EXPIRED("COUPON-005", "유효기간이 지난 쿠폰입니다.", 400),
	COUPON_NOT_FOUND("COUPON-006", "쿠폰을 찾을 수 없습니다.", 404),
	INVALID_DISCOUNT_VALUE("COUPON-007", "할인 값이 올바르지 않습니다.", 400),
	INVALID_COUPON_PERIOD("COUPON-008", "쿠폰 기간이 올바르지 않습니다.", 400),
	INVALID_COUPON_ISSUER("COUPON-009", "플랫폼 쿠폰만 선착순 이벤트로 등록할 수 있습니다.", 400),
	COUPON_EVENT_ALREADY_EXISTS("COUPON-010", "이미 이벤트가 등록된 쿠폰입니다.", 409),
	INVALID_COUPON_EVENT_OPEN_AT("COUPON-011", "오픈 시각은 쿠폰 발급 기간 안이어야 합니다.", 400),
	COUPON_NOT_YET_VALID("COUPON-012", "아직 사용 기간이 시작되지 않은 쿠폰입니다.", 400),
	COUPON_EVENT_NOT_FOUND("COUPON-013", "선착순 이벤트를 찾을 수 없습니다.", 404),
	COUPON_EVENT_NOT_OPENED("COUPON-014", "아직 선착순 이벤트 오픈 전입니다.", 400),
	COUPON_ALREADY_ISSUED("COUPON-015", "이미 발급받은 쿠폰입니다.", 409),
	COUPON_ISSUE_ENDED("COUPON-016", "쿠폰 발급 기간이 끝났습니다.", 400),
	COUPON_NOT_APPLICABLE("COUPON-017", "해당 상품에 사용할 수 없는 쿠폰입니다.", 400),
	COUPON_MIN_ORDER_AMOUNT_NOT_MET("COUPON-018", "최소 주문 금액을 충족하지 않는 쿠폰입니다.", 400),
	COUPON_ALREADY_ISSUING("COUPON-019", "발급이 시작된 쿠폰은 이름, 총수량, 발급 종료 시각만 바꿀 수 있습니다.", 409),
	INVALID_TOTAL_QUANTITY("COUPON-020", "총수량은 발급된 수량보다 적을 수 없습니다.", 400),
	COUPON_ALREADY_STOPPED("COUPON-021", "이미 발급이 중지된 쿠폰입니다.", 409),
	INVALID_COUPON_STATUS("COUPON-022", "쿠폰 상태는 발급 중지(STOPPED)로만 바꿀 수 있습니다.", 400);

	private final String code;
	private final String message;
	private final int status;
}
