package com.kimkimkimjeonjeoni.domain.coupon.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 보낸 필드만 바꾼다 (null이면 기존 값 유지)
@Getter
@NoArgsConstructor
public class CouponUpdateRequest {

	@Size(min = 1, max = 50, message = "쿠폰 이름은 1자 이상 50자 이하입니다.")
	// 안 보내면(null) 통과, 보냈는데 공백만 있으면 거절
	@Size(min = 1, max = 50, message = "쿠폰 이름은 1자 이상 50자 이하입니다.")
	@Pattern(regexp = ".*\\S.*", message = "쿠폰 이름은 공백만으로 이루어질 수 없습니다.")
	private String name;

	private CouponDiscountType discountType;

	@Positive(message = "할인 값은 0보다 커야 합니다.")
	private BigDecimal discountValue;

	@Positive(message = "최대 할인액은 0보다 커야 합니다.")
	private BigDecimal maxDiscountAmount;

	@PositiveOrZero(message = "최소 주문 금액은 0 이상입니다.")
	private BigDecimal minOrderAmount;

	@Min(value = 1, message = "총수량은 1 이상입니다.")
	private Integer totalQuantity;

	private LocalDateTime issueStartAt;

	private LocalDateTime issueEndAt;

	private LocalDateTime validStartAt;

	private LocalDateTime validEndAt;

	private Boolean stackable;
}
