package com.kimkimkimjeonjeoni.domain.seller.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

import jakarta.persistence.LockModeType;

public interface SellerRepository extends JpaRepository<Seller, Long> {

	Page<Seller> findAllByStatus(SellerStatus status, Pageable pageable);

	Optional<Seller> findByLoginId(String loginId);

	boolean existsByLoginId(String loginId);

	boolean existsByEmail(String email);

	boolean existsByBusinessNumber(String businessNumber);

	// 승인, 반려용: SELECT ... FOR UPDATE 로 셀러 행을 잠근다. (트랜잭션이 끝날 때 해제)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select s from Seller s where s.id = :id")
	Optional<Seller> findByIdForUpdate(
		@Param("id")
		Long id);

	// 주어진 셀러 중 해당 상태인 셀러의 ID만 (타임세일에서 정지된 셀러 상품을 거를 때 사용)
	@Query("select s.id from Seller s where s.id in :ids and s.status = :status")
	List<Long> findIdsByIdInAndStatus(
		@Param("ids")
		Collection<Long> ids,
		@Param("status")
		SellerStatus status);
}
