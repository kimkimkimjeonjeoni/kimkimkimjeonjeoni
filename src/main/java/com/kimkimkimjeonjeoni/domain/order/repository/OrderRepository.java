package com.kimkimkimjeonjeoni.domain.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
