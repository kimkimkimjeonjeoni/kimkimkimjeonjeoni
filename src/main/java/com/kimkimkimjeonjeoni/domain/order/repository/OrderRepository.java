package com.kimkimkimjeonjeoni.domain.order.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, Long>, OrderCustomRepository {

	Optional<Order> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

	Optional<Order> findByIdAndCustomerId(Long orderId, Long customerId);

	@Query("""
		SELECT o.id FROM Order o
		WHERE o.status = :status AND o.createdAt < :deadline
		ORDER BY o.createdAt ASC
		""")
	List<Long> findExpiredOrderIdList(
		@Param("status")
		OrderStatus status,
		@Param("deadline")
		LocalDateTime deadline,
		Limit limit);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
		SELECT o
		FROM Order o
		WHERE o.id = :orderId
			AND o.customerId = :customerId
		""")
	Optional<Order> findByIdAndCustomerIdForUpdate(
		@Param("orderId")
		Long orderId,
		@Param("customerId")
		Long customerId);
}
