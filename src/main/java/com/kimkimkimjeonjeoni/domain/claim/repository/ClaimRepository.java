package com.kimkimkimjeonjeoni.domain.claim.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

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

	// 다른 브랜드의 클레임이면 비어 있다
	Optional<Claim> findByIdAndBrandId(Long claimId, Long brandId);
}
