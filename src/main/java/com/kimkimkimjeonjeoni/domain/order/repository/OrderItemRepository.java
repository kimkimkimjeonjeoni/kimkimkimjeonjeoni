package com.kimkimkimjeonjeoni.domain.order.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
	List<OrderItem> findAllByOrderId(Long orderId);

	List<OrderItem> findAllByOrderIdOrderByIdAsc(Long orderId);

	Optional<OrderItem> findByIdAndOrderId(Long orderItemId, Long orderId);
}
