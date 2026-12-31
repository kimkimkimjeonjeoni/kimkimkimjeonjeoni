package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;

import jakarta.persistence.LockModeType;

public interface CustomerCouponRepository extends JpaRepository<CustomerCoupon, Long> {

	// 내 쿠폰함 (응답에 쿠폰 정보가 필요해 같이 조회)
	@EntityGraph(attributePaths = "coupon")
	Page<CustomerCoupon> findByCustomerId(Long customerId, Pageable pageable);

	@EntityGraph(attributePaths = "coupon")
	Page<CustomerCoupon> findByCustomerIdAndStatus(Long customerId, CustomerCouponStatus status, Pageable pageable);

	// 사용 가능 쿠폰: 미사용 + 유효 시작 <= now <= 만료 (CustomerCoupon.use와 같은 조건)
	@Query("select cc from CustomerCoupon cc join fetch cc.coupon c"
		+ " where cc.customerId = :customerId and cc.status = :status"
		+ " and c.validStartAt <= :now and cc.expiresAt >= :now"
		+ " order by cc.expiresAt asc")
	List<CustomerCoupon> findAvailableList(
		@Param("customerId")
		Long customerId,
		@Param("status")
		CustomerCouponStatus status,
		@Param("now")
		LocalDateTime now);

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

	// 유효기간이 지난 미사용 쿠폰을 한 번에 만료 처리 (영속성 컨텍스트와 어긋나지 않게 실행 후 비운다)
	@Modifying(clearAutomatically = true)
	@Query("update CustomerCoupon cc set cc.status = :expired where cc.status = :unused and cc.expiresAt < :now")

	int expireAll(
		@Param("unused")
		CustomerCouponStatus unused,
		@Param("expired")
		CustomerCouponStatus expired,
		@Param("now")
		LocalDateTime now);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			SELECT cc
			FROM CustomerCoupon cc
			WHERE cc.customerId = :customerId
				AND cc.orderId = :orderId
			ORDER BY cc.id
		""")
	List<CustomerCoupon> findAllByCustomerIdAndOrderIdForUpdate(
		@Param("customerId")
		Long customerId,
		@Param("orderId")
		Long orderId);

	// 등급 쿠폰 일괄 지급 (탈퇴, 정지 회원 제외)
	@Modifying(flushAutomatically = true)
	@Query(value = """
		insert into customer_coupons (customer_id, coupon_id, status, issued_at, expires_at)
		select id, :couponId, 'UNUSED', :issuedAt, :expiresAt from customers
		where grade = :grade and status = 'ACTIVE' and deleted_at is null
		""", nativeQuery = true)
	int issueToGrade(
		@Param("couponId")
		Long couponId,
		@Param("grade")
		String grade,
		@Param("issuedAt")
		LocalDateTime issuedAt,
		@Param("expiresAt")
		LocalDateTime expiresAt);
}
