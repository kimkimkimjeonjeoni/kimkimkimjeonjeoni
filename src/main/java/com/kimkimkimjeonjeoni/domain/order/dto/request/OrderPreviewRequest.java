package com.kimkimkimjeonjeoni.domain.order.dto.request;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class OrderPreviewRequest {
	private List<Long> cartItemIds;
	private Long platformCouponId;
	@Valid
	private List<OrderSellerCouponRequest> sellerCoupons = new ArrayList<>();

	@AssertTrue(message = "같은 장바구니 상품을 중복으로 선택할 수 없습니다.")
	public boolean isCartItemIdsUnique() {
		return cartItemIds == null || cartItemIds.stream().distinct().count() == cartItemIds.size();
	}

	@AssertTrue(message = "같은 상품의 쿠폰을 중복으로 지정할 수 없습니다.")
	public boolean isSellerCouponsUnique() {
		return sellerCoupons == null
			|| sellerCoupons.stream().map(OrderSellerCouponRequest::getCartItemId).distinct().count() == sellerCoupons
				.size();
	}
}
