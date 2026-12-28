package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "order.expiration.enabled", havingValue = "true", matchIfMissing = true)
public class OrderExpirationScheduler {

	private static final Duration PAYMENT_TIMEOUT = Duration.ofMinutes(30);
	private static final int BATCH_SIZE = 100;

	private final OrderService orderService;
	private final OrderExpirationProcessor orderExpirationProcessor;

	// 1분마다 결제 시간이 지난 주문을 만료 처리
	@Scheduled(fixedDelay = 60_000)
	public void expireUnpaidOrders() {
		LocalDateTime deadline = LocalDateTime.now().minus(PAYMENT_TIMEOUT);
		List<Long> orderIds = orderService.findExpiredOrderIdList(deadline, BATCH_SIZE);
		for (Long orderId : orderIds) {
			try {
				orderExpirationProcessor.expire(orderId);
			} catch (Exception e) {
				log.error("주문 만료 처리 실패 orderId={}", orderId, e);
			}
		}
	}
}
