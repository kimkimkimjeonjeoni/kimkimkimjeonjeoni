package com.kimkimkimjeonjeoni.domain.order.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {

	Optional<Order> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);
}
