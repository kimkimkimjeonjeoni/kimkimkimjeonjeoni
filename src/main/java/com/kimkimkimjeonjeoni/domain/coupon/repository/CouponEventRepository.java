package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CouponEvent;

public interface CouponEventRepository extends JpaRepository<CouponEvent, Long> {

	boolean existsByCouponId(Long couponId);

	Optional<CouponEvent> findByCouponId(Long couponId);

	// 목록 응답에 쿠폰 정보를 함께 보여주므로 쿠폰을 같이 조회합니다.
	@Override
	@EntityGraph(attributePaths = "coupon")
	Page<CouponEvent> findAll(Pageable pageable);
}
