package com.kimkimkimjeonjeoni.domain.customer.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;

import jakarta.persistence.LockModeType;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>, CustomerSearchRepository {

	Optional<Customer> findByLoginIdAndDeletedAtIsNull(String loginId);

	boolean existsByLoginId(String loginId);

	boolean existsByEmail(String email);

	Optional<Customer> findByIdAndDeletedAtIsNull(Long id);

	// 회원 잠금 조회 (탈퇴 회원 제외)
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT c FROM Customer c WHERE c.id = :customerId AND c.deletedAt IS NULL")
	Optional<Customer> findActiveByIdForUpdate(
		@Param("customerId")
		Long customerId);
}
