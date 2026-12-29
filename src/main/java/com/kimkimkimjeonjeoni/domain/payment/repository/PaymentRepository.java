package com.kimkimkimjeonjeoni.domain.payment.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;

import io.lettuce.core.dynamic.annotation.Param;
import jakarta.persistence.LockModeType;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
	Optional<Payment> findByOrderId(Long orderId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT p FROM Payment p WHERE p.orderId = :orderId")
	Optional<Payment> findByOrderIdForUpdate(
		@Param("orderId")
		Long orderId);

	Optional<Payment> findByPortonePaymentId(String portonePaymentId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT p FROM Payment p WHERE p.portonePaymentId = :portonePaymentId")
	Optional<Payment> findByPortonePaymentIdForUpdate(String portonePaymentId);
}
