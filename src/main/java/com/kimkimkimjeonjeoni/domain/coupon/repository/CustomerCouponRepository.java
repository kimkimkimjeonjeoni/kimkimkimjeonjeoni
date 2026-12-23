package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.util.Optional;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;

import jakarta.persistence.LockModeType;

public interface CustomerCouponRepository extends JpaRepository<CustomerCoupon, Long> {

	// 1인 1매 확인
	boolean existsByCustomerIdAndCouponId(Long customerId, Long couponId);

	// 주문 시 쿠폰 사용(use) 전 조회: 같은 쿠폰 동시 이중 사용 방지
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select cc from CustomerCoupon cc where cc.id = :id and cc.customerId = :customerId")
	Optional<CustomerCoupon> findByIdAndCustomerIdForUpdate(
		@Param("id")
		Long id,
		@Param("customerId")
		Long customerId);

	// 본인 소유 쿠폰 일괄 조회
	@Query("""
			SELECT cc
			FROM CustomerCoupon cc
			JOIN FETCH cc.coupon
			WHERE cc.customerId = :customerId
				AND cc.id IN :customerCouponIds
		""")
	List<CustomerCoupon> findAllByCustomerIdAndCustomerCouponIds(
		@Param("customerId")
		Long customerId,
		@Param("customerCouponIds")
		Collection<Long> customerCouponIds);

}
