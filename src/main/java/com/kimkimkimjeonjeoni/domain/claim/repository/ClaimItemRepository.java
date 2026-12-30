package com.kimkimkimjeonjeoni.domain.claim.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;

public interface ClaimItemRepository extends JpaRepository<ClaimItem, Long> {

	// 여러 클레임의 상품을 한 번에 조회 (WHERE claim_id IN (...))
	List<ClaimItem> findAllByClaimIdInOrderByIdAsc(Collection<Long> claimIds);

	// 주문 상품에 진행 중이 클레임
	@Query("""
		SELECT COUNT(ci) > 0
		FROM ClaimItem ci
		JOIN Claim c ON c.id = ci.claimId
		WHERE ci.orderItemId = :orderItemId
			AND c.status IN :statuses
		""")
	boolean existsByOrderItemIdAndClaimStatusIn(
		@Param("orderItemId")
		Long orderItemId,
		@Param("statuses")
		Collection<ClaimStatus> statuses);

	// 진행 중인 클레임이 있는 주문 상품 ID 목록
	@Query("""
		SELECT DISTINCT ci.orderItemId
		FROM ClaimItem ci
		JOIN Claim c ON c.id = ci.claimId
		WHERE ci.orderItemId IN :orderItemIds
			AND c.status IN :statuses
		""")
	List<Long> findOrderItemIdListByClaimStatusIn(
		@Param("orderItemIds")
		Collection<Long> orderItemIds,
		@Param("statuses")
		Collection<ClaimStatus> statuses);
}
