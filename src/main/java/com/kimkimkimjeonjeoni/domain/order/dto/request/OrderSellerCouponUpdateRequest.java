package com.kimkimkimjeonjeoni.domain.order.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class OrderSellerCouponUpdateRequest {
	@NotNull(message = "장바구니 상품 ID는 필수입니다.")
	private Long cartItemId;

	// 적용할 회원 쿠폰 ID, null 이면 이 상품의 쿠폰 해제
	private Long customerCouponId;
}
