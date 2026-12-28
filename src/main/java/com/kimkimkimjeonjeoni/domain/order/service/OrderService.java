package com.kimkimkimjeonjeoni.domain.order.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {

	private final OrderRepository orderRepository;
	private final OrderItemRepository orderItemRepository;

	// 기능 : 같은 멱등성 키로 이미 만든 주문 조회 (결제 대기 중이 아니면 다시 결제하지 못하도록 예외)
	public Optional<Order> findDuplicateOrder(Long customerId, String idempotencyKey, String requestHash) {
		Optional<Order> order = orderRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
		if (order.isPresent() && !order.get().isCreatedBy(requestHash)) {
			throw new BusinessException(OrderErrorCode.IDEMPOTENCY_KEY_REUSED);
		}
		if (order.isPresent() && !order.get().isPendingPayment()) {
			throw new BusinessException(OrderErrorCode.ORDER_ALREADY_PROCESSED);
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

	// 기능 : 주문 상품 전체 취소
	@Transactional(propagation = Propagation.MANDATORY)
	public void cancelOrderItemList(Long orderId) {
		orderItemRepository.findAllByOrderId(orderId).forEach(OrderItem::markCancelled);
	}

	// 기능 : 결제 시간 지난 주문 ID 목록 조회
	public List<Long> findExpiredOrderIdList(LocalDateTime deadline, int limit) {
		return orderRepository.findExpiredOrderIdList(OrderStatus.PENDING_PAYMENT, deadline, Limit.of(limit));
	}

	// 기능 : 주문 조회
	public Order findOrder(Long orderId) {
		return orderRepository.findById(orderId).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
	}

	// 기능 : 주문 상품별 수량 ( Map<상품 ID, 수량> )
	public Map<Long, Integer> findStockQuantities(Long orderId) {
		return orderItemRepository.findAllByOrderId(orderId).stream()
			.collect(Collectors.toMap(
				item -> item.getProduct().getProductId(),
				OrderItem::getQuantity,
				Integer::sum));
	}
}
