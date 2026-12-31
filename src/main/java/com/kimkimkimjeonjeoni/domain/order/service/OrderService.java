package com.kimkimkimjeonjeoni.domain.order.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderListResponse;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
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

	// 기능 : 같은 멱등성 키로 이미 만든 주문 조회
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
		findOrderItemList(orderId).forEach(OrderItem::markCancelled);
	}

	// 기능 : 결제 시간 지난 주문 ID 목록 조회
	public List<Long> findExpiredOrderIdList(LocalDateTime deadline, Long afterId, int limit) {
		return orderRepository.findExpiredOrderIdList(OrderStatus.PENDING_PAYMENT, deadline, afterId, Limit.of(limit));
	}

	// 기능 : 주문 상품별 수량 ( Map<상품 ID, 수량> )
	public Map<Long, Integer> findStockQuantities(Long orderId) {
		return findOrderItemList(orderId).stream()
			.collect(Collectors.toMap(
				item -> item.getProduct().getProductId(),
				OrderItem::getQuantity,
				Integer::sum));
	}

	// 기능 : 주문 상품별 타임세일 수량 ( Map<타임세일 상품 ID, 수량> )
	public Map<Long, Integer> findTimeSaleQuantities(Long orderId) {
		return findOrderItemList(orderId).stream()
			.filter(item -> item.getTimeSaleProductId() != null)
			.collect(Collectors.toMap(OrderItem::getTimeSaleProductId, OrderItem::getQuantity, Integer::sum));
	}

	// 기능 : 주문 상품 목록 페이지 조회
	public Page<OrderListResponse> findOrderList(Long customerId, OrderSearchRequest request) {
		return orderRepository.findOrderList(customerId, request).map(OrderListResponse::from);
	}

	// 기능 : 주문 상품 목록 조회
	public List<OrderItem> findOrderItemList(Long orderId) {
		return orderItemRepository.findAllByOrderIdOrderByIdAsc(orderId);
	}

	// 기능 : 주문 조회
	public Order findOrder(Long orderId) {
		return orderRepository.findById(orderId).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
	}

	// 기능 : 주문 조회 (비관적 락)
	@Transactional(propagation = Propagation.MANDATORY)
	public Order findOrderForUpdate(Long orderId) {
		return orderRepository.findByIdForUpdate(orderId).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
	}

	// 기능 : 본인 주문 조회
	public Order findMyOrder(Long customerId, Long orderId) {
		return orderRepository.findByIdAndCustomerId(orderId, customerId).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
	}

	// 기능 : 본인 주문 조회 (비관적 락)
	@Transactional(propagation = Propagation.MANDATORY)
	public Order findMyOrderForUpdate(Long customerId, Long orderId) {
		return orderRepository.findByIdAndCustomerIdForUpdate(orderId, customerId).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_NOT_FOUND));
	}

	// 기능 : 주문의 상품 조회
	public OrderItem findOrderItem(Long orderId, Long orderItemId) {
		return orderItemRepository.findByIdAndOrderId(orderItemId, orderId).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_FOUND));
	}

	// 기능 : 주문의 모든 상품이 끝났는지 검증
	public boolean allOrderItemFinished(Long orderId) {
		return findOrderItemList(orderId).stream()
			.allMatch(item -> item.getStatus().isFinished());
	}

	// 기능 : 스캐줄러 자동 확정 가능 주문 조회
	public List<Long> findAutoConfirmOrderIdList(LocalDateTime deadline, Long lastOrderId, int limit) {
		return orderRepository.findAutoConfirmOrderIdList(OrderItemStatus.DELIVERED, deadline, lastOrderId,
			Limit.of(limit));
	}

	// 기능 : 셀러 주문 상품의 주문 ID
	public Long findOrderIdOfSellerItem(Long brandId, Long orderItemId) {
		return orderItemRepository.findOrderIdOfSellerItem(brandId, orderItemId, OrderStatus.PAID_STATUSES).orElseThrow(
			() -> new BusinessException(OrderErrorCode.ORDER_ITEM_NOT_FOUND));
	}

	// 주문에 포함된 상품 ID 목록
	public List<Long> findProductIdList(Long orderId) {
		return orderItemRepository.findProductIdListByOrderId(orderId);
	}
}
