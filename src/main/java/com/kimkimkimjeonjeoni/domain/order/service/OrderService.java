package com.kimkimkimjeonjeoni.domain.order.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;

	// 기능 : 같은 멱등성 키로 이미 만든 주문 조회
	public Optional<Order> findDuplicateOrder(Long customerId, String idempotencyKey, String requestHash) {
		Optional<Order> order = orderRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
		if (order.isPresent() && !order.get().isCreatedBy(requestHash)) {
			throw new BusinessException(OrderErrorCode.IDEMPOTENCY_KEY_REUSED);
		}
		return order;
	}

	// 기능 : 주문 생성
	@Transactional
	public Order createOrder(Long customerId, DeliveryInfoSnapshot deliveryInfo, OrderCalculation calculation,
		String idempotencyKey, String requestHash) {
		Order order = Order.create(customerId, deliveryInfo, calculation, idempotencyKey, requestHash);
		return orderRepository.save(order);
	}

	// 기능 : 주문 상품 저장
	@Transactional
	public void createOrderItemList(Long orderId, List<OrderItemCalculation> items) {
		orderItemRepository.saveAll(items.stream()
			.map(item -> OrderItem.create(orderId, item))
			.toList());
	}
}
