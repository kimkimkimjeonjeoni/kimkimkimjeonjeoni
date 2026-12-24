package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

public interface CouponEventRepository extends JpaRepository<CouponEvent, Long> {

	boolean existsByCouponId(Long couponId);

	Optional<CouponEvent> findByCouponId(Long couponId);

	// 목록 응답에 쿠폰 정보를 함께 보여주므로 쿠폰을 같이 조회합니다.
	@Override
	@EntityGraph(attributePaths = "coupon")
	Page<CouponEvent> findAll(Pageable pageable);

	// 고객 선착순 쿠폰 목록: 쿠폰 상태와 발급 종료 시각으로 거르고, 응답에 쿠폰 정보가 필요해 같이 조회합니다.
	@EntityGraph(attributePaths = "coupon")
	Page<CouponEvent> findByCouponStatusAndCouponIssueEndAtAfter(CouponStatus status, LocalDateTime now,
		Pageable pageable);
}
