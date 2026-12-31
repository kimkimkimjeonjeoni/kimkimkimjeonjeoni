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
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;

import jakarta.persistence.LockModeType;

public interface OrderRepository extends JpaRepository<Order, Long>, OrderCustomRepository {

	Optional<Order> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

	Optional<Order> findByIdAndCustomerId(Long orderId, Long customerId);

	boolean existsByIdAndCustomerId(Long orderId, Long customerId);

	// 만료된 주문 조회
	@Query("""
		SELECT o.id FROM Order o
		WHERE o.status = :status AND o.createdAt < :deadline AND o.id > :afterId
		ORDER BY o.id ASC
		""")
	List<Long> findExpiredOrderIdList(
		@Param("status")
		OrderStatus status,
		@Param("deadline")
		LocalDateTime deadline,
		@Param("afterId")
		Long afterId,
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

	// 주문 잠금 조회
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT o FROM Order o WHERE o.id = :orderId")
	Optional<Order> findByIdForUpdate(
		@Param("orderId")
		Long orderId);

	// 자동 구매 확정 대상 주문 ID
	@Query("""
			SELECT DISTINCT oi.orderId
			FROM OrderItem oi
			WHERE oi.status = :status AND oi.deliveredAt < :deadline AND oi.orderId > :lastOrderId
			ORDER BY oi.orderId
		""")
	List<Long> findAutoConfirmOrderIdList(
		@Param("status")
		OrderItemStatus status,
		@Param("deadline")
		LocalDateTime deadline,
		@Param("lastOrderId")
		Long lastOrderId,
		Limit limit);
}
