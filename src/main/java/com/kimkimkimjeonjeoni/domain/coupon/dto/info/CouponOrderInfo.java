package com.kimkimkimjeonjeoni.domain.coupon.dto.info;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CouponOrderInfo {

	private final CustomerCoupon customerCoupon;

	public static CouponOrderInfo from(CustomerCoupon customerCoupon) {
		return new CouponOrderInfo(customerCoupon);
	}

	public Long getCustomerCouponId() {
		return customerCoupon.getId();
	}

	public boolean isStackable() {
		return customerCoupon.getCoupon().isStackable();
	}

	// 할인 계산
	public long calculateDiscount(long amount) {
		return customerCoupon.getCoupon().calculateDiscount(amount);
	}

	// 셀러 쿠폰을 상품에 적용할 수 있는지
	public boolean isSellerCouponApplicable(Long brandId, long amount, LocalDateTime now) {
		return customerCoupon.isUsable(now)
			&& customerCoupon.getCoupon().isSellerCouponOf(brandId)
			&& customerCoupon.getCoupon().isMinOrderAmountMet(amount);
	}

	// 셀러 쿠폰 검증 (사용 가능 여부 + 브랜드)
	public void validateSellerCoupon(Long brandId, LocalDateTime now) {
		customerCoupon.validateUsable(now);
		if (!customerCoupon.getCoupon().isSellerCouponOf(brandId)) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_APPLICABLE);
		}
	}

	// 플랫폼 쿠폰 검증
	public void validatePlatformCoupon(LocalDateTime now) {
		customerCoupon.validateUsable(now);
		if (!customerCoupon.getCoupon().isPlatformCoupon()) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_APPLICABLE);
		}
	}

	public String getCouponName() {
		return customerCoupon.getCoupon().getName();
	}

	public boolean isPlatformCoupon() {
		return customerCoupon.getCoupon().isPlatformCoupon();
	}

	public boolean isSellerCouponOf(Long brandId) {
		return customerCoupon.getCoupon().isSellerCouponOf(brandId);
	}

	public boolean isMinOrderAmountMet(long amount) {
		return customerCoupon.getCoupon().isMinOrderAmountMet(amount);
	}
}
