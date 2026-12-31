package com.kimkimkimjeonjeoni.domain.coupon.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponStatus;

import jakarta.persistence.LockModeType;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

	Page<Coupon> findAllByIssueType(CouponIssueType issueType, Pageable pageable);

	// 셀러 쿠폰 목록 (issueType = SELLER, 내 브랜드)
	Page<Coupon> findAllByIssueTypeAndBrandId(CouponIssueType issueType, Long brandId, Pageable pageable);

	// 브랜드 쿠폰 받기 목록: 지금 받을 수 있는 쿠폰만 (발급 기간 안, 남은 수량 > 0)
	// 발급 수량과 총수량, 두 컬럼끼리 비교해야 해서 메서드 이름 대신 JPQL로 쓴다
	@Query("""
		select c from Coupon c
		where c.issueType = :issueType and c.brandId = :brandId and c.status = :status
		and c.issueStartAt <= :now and c.issueEndAt >= :now
		and c.issuedQuantity < c.totalQuantity
		order by c.issueEndAt asc
		""")
	List<Coupon> findIssuableList(
		@Param("issueType")
		CouponIssueType issueType,
		@Param("brandId")
		Long brandId,
		@Param("status")
		CouponStatus status,
		@Param("now")
		LocalDateTime now);

	// 선착순 발급용: SELECT ... FOR UPDATE 로 쿠폰 행을 잠근다. (트랜잭션이 끝날 때 해제)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from Coupon c where c.id = :id")
	Optional<Coupon> findByIdForUpdate(
		@Param("id")
		Long id);

	// 일괄 지급 건수를 총수량과 발급 수량에 반영
	@Modifying(flushAutomatically = true)
	@Query("update Coupon c set c.totalQuantity = :quantity, c.issuedQuantity = :quantity where c.id = :id")
	void updateIssuedAll(
		@Param("id")
		Long id,
		@Param("quantity")
		int quantity);
}
