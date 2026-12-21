package com.kimkimkimjeonjeoni.domain.coupon.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;

public interface CustomerCouponRepository extends JpaRepository<CustomerCoupon, Long> {

	// 1인 1매 확인
	boolean existsByCustomerIdAndCouponId(Long customerId, Long couponId);
}
