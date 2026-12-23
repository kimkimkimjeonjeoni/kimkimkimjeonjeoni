package com.kimkimkimjeonjeoni.domain.coupon.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

	Page<Coupon> findAllByIssueType(CouponIssueType issueType, Pageable pageable);
}
