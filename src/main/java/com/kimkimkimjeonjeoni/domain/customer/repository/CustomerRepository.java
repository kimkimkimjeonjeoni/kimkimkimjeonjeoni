package com.kimkimkimjeonjeoni.domain.customer.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;

import jakarta.persistence.LockModeType;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>, CustomerSearchRepository {

	Optional<Customer> findByLoginIdAndDeletedAtIsNull(String loginId);

	boolean existsByLoginId(String loginId);

	boolean existsByEmail(String email);

	Optional<Customer> findByIdAndDeletedAtIsNull(Long id);

	boolean existsByIdAndDeletedAtIsNull(Long id);

	// 회원 잠금 조회 (비관적 락, 탈퇴 회원 제외)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM Customer c WHERE c.id = :customerId AND c.deletedAt IS NULL")
	Optional<Customer> findActiveByIdForUpdate(
		@Param("customerId")
		Long customerId);

	@Modifying // 몇 건이 바뀌었는지 숫자로 받음(int)
	@Query("UPDATE Customer c SET c.grade = :grade, c.updatedAt = :now "
		+ "WHERE c.deletedAt IS NULL AND c.grade <> :grade " // <> -> 같지 않다. 이미 같은 등급이면 제외한다.
		+ "AND c.totalPurchaseAmount >= :min AND c.totalPurchaseAmount < :max")
	int updateGrade(GradeName grade, long min, long max, LocalDateTime now);
}
