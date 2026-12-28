package com.kimkimkimjeonjeoni.domain.coupon.dto.request;

import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CouponStatusUpdateRequest {

	@NotNull(message = "변경할 상태는 필수입니다.")
	private CouponStatus status;
}
