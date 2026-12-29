package com.kimkimkimjeonjeoni.domain.cart.dto.request;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CartItemCouponUpdateRequest {

	// 고객이 보유한 쿠폰 ID, null이면 적용한 쿠폰을 해제한다
	private Long memberCouponId;
}
