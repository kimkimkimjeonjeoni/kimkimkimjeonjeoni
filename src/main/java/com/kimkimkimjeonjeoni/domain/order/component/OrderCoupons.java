package com.kimkimkimjeonjeoni.domain.order.component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.kimkimkimjeonjeoni.domain.coupon.dto.info.CouponOrderInfo;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

// 주문에 적용할 쿠폰: 상품별 셀러 쿠폰 + 플랫폼 쿠폰
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCoupons {

	private final Map<Long, CouponOrderInfo> sellerCouponsByCartItemId;
	private final CouponOrderInfo platformCoupon; // 없으면 null

	public static OrderCoupons of(Map<Long, CouponOrderInfo> sellerCouponsByCartItemId,
		CouponOrderInfo platformCoupon) {
		return new OrderCoupons(Map.copyOf(sellerCouponsByCartItemId), platformCoupon);
	}

	// 상품에 적용할 셀러 쿠폰 ID
	public Long getSellerCouponId(Long cartItemId) {
		CouponOrderInfo sellerCoupon = sellerCouponsByCartItemId.get(cartItemId);
		return sellerCoupon == null ? null : sellerCoupon.getCustomerCouponId();
	}

	// 플랫폼 쿠폰 ID
	public Long getPlatformCouponId() {
		return platformCoupon == null ? null : platformCoupon.getCustomerCouponId();
	}

	// 상품의 셀러 쿠폰 할인
	public long calculateSellerDiscount(Long cartItemId, long amount) {
		return calculateDiscount(sellerCouponsByCartItemId.get(cartItemId), amount);
	}

	// 플랫폼 쿠폰 할인
	public long calculatePlatformDiscount(long amount) {
		return calculateDiscount(platformCoupon, amount);
	}

	// 할인 금액은 0 이상, 대상 금액 이하로 제한
	private long calculateDiscount(CouponOrderInfo coupon, long amount) {
		if (coupon == null) {
			return 0;
		}
		return Math.max(0, Math.min(coupon.calculateDiscount(amount), amount));
	}

	public List<Long> getCouponIds() {
		List<Long> couponIds = new ArrayList<>(sellerCouponsByCartItemId.values().stream()
			.map(CouponOrderInfo::getCustomerCouponId)
			.toList());
		if (platformCoupon != null) {
			couponIds.add(platformCoupon.getCustomerCouponId());
		}
		return couponIds;
	}
}
