package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.customer.service.PurchaseService;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderAutoConfirmProcessor {

	private final OrderService orderService;
	private final ClaimService claimService;
	private final PurchaseService purchaseService;

	// 주문 자동 구매 확정
	@Transactional
	public void confirm(Long orderId, LocalDateTime deadline) {
		Order order = orderService.findOrderForUpdate(orderId);
		if (!order.isPaid()) {
			return; // 이미 처리된 경우
		}

		List<OrderItem> orderItems = orderService.findOrderItemList(orderId);
		Set<Long> activeClaimOrderItemIds = claimService.findActiveClaimOrderItemIds(
			orderItems.stream().map(OrderItem::getId).toList());

		LocalDateTime now = LocalDateTime.now();
		orderItems.stream()
			.filter(item -> item.isAutoConfirmable(deadline))
			.filter(item -> !activeClaimOrderItemIds.contains(item.getId())) // 반품 진행 중이면 그대로 둠
			.forEach(item -> {
				item.confirm(now);
				purchaseService.addPurchase(order.getCustomerId(), orderId, item.getId(), item.getRefundableAmount());
			});

		if (orderItems.stream().allMatch(item -> item.getStatus().isFinished())) {
			order.markCompleted();
		}

	}
}
