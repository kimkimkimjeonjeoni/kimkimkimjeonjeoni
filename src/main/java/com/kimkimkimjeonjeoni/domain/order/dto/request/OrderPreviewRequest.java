package com.kimkimkimjeonjeoni.domain.order.dto.request;

import java.util.List;
import java.util.Objects;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class OrderPreviewRequest {
	private List<@NotNull(message = "장바구니 상품 ID는 null일 수 없습니다.") Long> cartItemIds;
	private Long platformCouponId;
	@Valid
	private List<@NotNull(message = "쿠폰 변경 항목은 null일 수 없습니다.") OrderSellerCouponUpdateRequest> sellerCoupons;

	@AssertTrue(message = "같은 장바구니 상품을 중복으로 선택할 수 없습니다.")
	public boolean isCartItemIdsUnique() {
		return cartItemIds == null || cartItemIds.stream().distinct().count() == cartItemIds.size();
	}

	@AssertTrue(message = "같은 상품의 쿠폰을 중복으로 지정할 수 없습니다.")
	public boolean isSellerCouponsUnique() {
		if (sellerCoupons == null) {
			return true;
		}
		List<Long> couponCartItemIds = sellerCoupons.stream()
			.filter(Objects::nonNull)
			.map(OrderSellerCouponUpdateRequest::getCartItemId)
			.toList();
		return couponCartItemIds.stream().distinct().count() == couponCartItemIds.size();
	}

	public List<Long> getCartItemIds() {
		return cartItemIds == null ? List.of() : cartItemIds;
	}

	public List<OrderSellerCouponUpdateRequest> getSellerCoupons() {
		return sellerCoupons == null ? List.of() : sellerCoupons;
	}
}
