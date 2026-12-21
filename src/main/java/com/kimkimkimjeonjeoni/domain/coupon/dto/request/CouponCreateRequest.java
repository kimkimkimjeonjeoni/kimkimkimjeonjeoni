package com.kimkimkimjeonjeoni.domain.coupon.dto.request;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CouponCreateRequest {

	@NotBlank(message = "쿠폰 이름은 필수입니다.")
	@Size(max = 50, message = "쿠폰 이름은 50자 이하입니다.")
	private String name;

	@NotNull(message = "할인 방식은 필수입니다.")
	private CouponDiscountType discountType;

	@NotNull(message = "할인 값은 필수입니다.")
	@Positive(message = "할인 값은 0보다 커야 합니다.")
	private BigDecimal discountValue;

	@Positive(message = "최대 할인액은 0보다 커야 합니다.")
	private BigDecimal maxDiscountAmount;

	@PositiveOrZero(message = "최소 주문 금액은 0 이상입니다.")
	private BigDecimal minOrderAmount;

	@Min(value = 1, message = "총수량은 1 이상입니다.")
	private int totalQuantity;

	@NotNull(message = "발급 시작 시각은 필수입니다.")
	private LocalDateTime issueStartAt;

	@NotNull(message = "발급 종료 시각은 필수입니다.")
	private LocalDateTime issueEndAt;

	@NotNull(message = "유효 시작 시각은 필수입니다.")
	private LocalDateTime validStartAt;

	@NotNull(message = "유효 종료 시각은 필수입니다.")
	private LocalDateTime validEndAt;

	private boolean stackable;
}
