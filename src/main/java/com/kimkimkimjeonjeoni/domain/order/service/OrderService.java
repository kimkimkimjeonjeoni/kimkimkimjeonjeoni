package com.kimkimkimjeonjeoni.domain.order.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

	private final OrderRepository orderRepository;

	// public Page<OrderListResponse> findOrderList(Long customerId, OrderSearchRequest request) {
	// 	return orderRepository.findOrderList(customerId, request);
	// }
}
