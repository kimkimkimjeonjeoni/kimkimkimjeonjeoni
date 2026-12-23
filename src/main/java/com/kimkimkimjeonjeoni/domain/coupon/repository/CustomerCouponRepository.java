package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;

public interface CustomerCouponRepository extends JpaRepository<CustomerCoupon, Long> {

	// 1인 1매 확인
	boolean existsByCustomerIdAndCouponId(Long customerId, Long couponId);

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
