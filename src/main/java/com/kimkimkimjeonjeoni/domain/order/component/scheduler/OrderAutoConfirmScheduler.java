package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "order.auto-confirm.enabled", havingValue = "true", matchIfMissing = true)
public class OrderAutoConfirmScheduler {
	private static final int BATCH_SIZE = 100;

	private final OrderService orderService;
	private final OrderAutoConfirmProcessor orderAutoConfirmProcessor;

	// 매일 배송 완료 후 반품 기간이 지난 상품을 자동 구매 확정
	@Scheduled(cron = "0 0 19 * * *", zone = "UTC")
	@SchedulerLock(name = "order-auto-confirm", lockAtMostFor = "30m", lockAtLeastFor = "1m")
	public void confirmDeliveredOrders() {
		LocalDateTime deadline = LocalDateTime.now().minusDays(OrderItem.RETURN_PERIOD_DAYS);
		Long lastOrderId = 0L;
		List<Long> orderIds;
		// 건너뛰거나 실패한 주문이 다음 주문을 막지 않도록, 마지막으로 처리한 주문 ID 다음부터 이어서 조회한다
		do {
			orderIds = orderService.findAutoConfirmOrderIdList(deadline, lastOrderId, BATCH_SIZE);
			for (Long orderId : orderIds) {
				try {
					orderAutoConfirmProcessor.confirm(orderId, deadline);
				} catch (Exception e) {
					log.error("자동 구매 확정 실패 orderId={}", orderId, e);
				}
				lastOrderId = orderId;
			}
		} while (orderIds.size() == BATCH_SIZE);
	}

}
