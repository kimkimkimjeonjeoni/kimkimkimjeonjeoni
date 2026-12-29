package com.kimkimkimjeonjeoni.domain.customer.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long>, CustomerSearchRepository {

	Optional<Customer> findByLoginIdAndDeletedAtIsNull(String loginId);

	boolean existsByLoginId(String loginId);

	boolean existsByEmail(String email);

	Optional<Customer> findByIdAndDeletedAtIsNull(Long id);
}
