package com.kimkimkimjeonjeoni.domain.coupon.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponIssueResponse;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponEventRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerCouponService {

	private final CouponRepository couponRepository;
	private final CouponEventRepository couponEventRepository;
	private final CustomerCouponRepository customerCouponRepository;

	// 선착순 쿠폰 발급
	@Transactional
	public CouponIssueResponse issueCoupon(Long customerId, Long couponId) {
		LocalDateTime now = LocalDateTime.now();

		CouponEvent couponEvent = couponEventRepository.findByCouponId(couponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_EVENT_NOT_FOUND));
		if (now.isBefore(couponEvent.getOpenAt())) {
			throw new BusinessException(CouponErrorCode.COUPON_EVENT_NOT_OPENED);
		}

		Coupon coupon = couponRepository.findByIdForUpdate(couponId)
			.orElseThrow(() -> new BusinessException(CouponErrorCode.COUPON_NOT_FOUND));
		coupon.validateIssuable(now);

		if (customerCouponRepository.existsByCustomerIdAndCouponId(customerId, couponId)) {
			throw new BusinessException(CouponErrorCode.COUPON_ALREADY_ISSUED);
		}

		coupon.increaseIssuedQuantity();
		CustomerCoupon customerCoupon = customerCouponRepository.save(CustomerCoupon.create(customerId, coupon, now));
		return CouponIssueResponse.from(customerCoupon);
	}
}
