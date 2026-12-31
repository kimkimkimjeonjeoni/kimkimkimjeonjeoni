package com.kimkimkimjeonjeoni.domain.claim.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import jakarta.persistence.LockModeType;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

	// 브랜드에 들어온 클레임 목록 (유형, 상태는 값이 있을 때만 적용)
	@Query("""
		SELECT c
		FROM Claim c
		WHERE c.brandId = :brandId
			AND (:claimType IS NULL OR c.claimType = :claimType)
			AND (:status IS NULL OR c.status = :status)
		""")
	Page<Claim> findSellerClaimList(
		@Param("brandId")
		Long brandId,
		@Param("claimType")
		ClaimType claimType,
		@Param("status")
		ClaimStatus status,
		Pageable pageable);

	// 다른 사람의 클레임이면 비어 있다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM Claim c WHERE c.id = :claimId AND c.customerId = :customerId")
	Optional<Claim> findByIdAndCustomerIdForUpdate(
		@Param("claimId")
		Long claimId,
		@Param("customerId")
		Long customerId);

	// 다른 브랜드의 클레임이면 비어 있다
	Optional<Claim> findByIdAndBrandId(Long claimId, Long brandId);

	// 상태 변경용 잠금 조회: 동시에 온 요청이 같은 상태를 보고 함께 처리되지 않게 한다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM Claim c WHERE c.id = :claimId AND c.brandId = :brandId")
	Optional<Claim> findByIdAndBrandIdForUpdate(
		@Param("claimId")
		Long claimId,
		@Param("brandId")
		Long brandId);

	// 다른 사람의 클레임이면 비어 있다
	Optional<Claim> findByIdAndCustomerId(Long claimId, Long customerId);

	// 같은 멱등성 키로 이미 만든 클레임
	Optional<Claim> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

	// 내 클레임 목록 조회
	Page<Claim> findAllByCustomerId(Long customerId, Pageable pageable);

	// 다른 브랜드의 클레임이면 비어 있다
	@Query("SELECT c.orderId FROM Claim c WHERE c.id = :claimId AND c.brandId = :brandId")
	Optional<Long> findOrderIdByIdAndBrandId(
		@Param("claimId")
		Long claimId,
		@Param("brandId")
		Long brandId);

}
