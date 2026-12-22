package com.kimkimkimjeonjeoni.domain.coupon.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CouponEventCreateRequest {

	@NotNull(message = "쿠폰 ID는 필수입니다.")
	private Long couponId;

	@NotBlank(message = "이벤트 이름은 필수입니다.")
	@Size(max = 50, message = "이벤트 이름은 50자 이하입니다.")
	private String name;

	@NotNull(message = "오픈 시각은 필수입니다.")
	private LocalDateTime openAt;
}
