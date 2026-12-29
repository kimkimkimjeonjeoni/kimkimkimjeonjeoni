package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;

import jakarta.persistence.LockModeType;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

	Page<Coupon> findAllByIssueType(CouponIssueType issueType, Pageable pageable);

	// 셀러 쿠폰 목록 (issueType = SELLER, 내 브랜드)
	Page<Coupon> findAllByIssueTypeAndBrandId(CouponIssueType issueType, Long brandId, Pageable pageable);

	// 선착순 발급용: SELECT ... FOR UPDATE 로 쿠폰 행을 잠근다. (트랜잭션이 끝날 때 해제)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Coupon c where c.id = :id")
	Optional<Coupon> findByIdForUpdate(
		@Param("id")
		Long id);
}
