package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmer;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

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
	private final PaymentService paymentService;
	private final PaymentConfirmer paymentConfirmer;
	private final OrderExpirationProcessor orderExpirationProcessor;

	// 1분마다 결제 시간이 지난 주문을 만료 처리
	@Scheduled(fixedDelay = 60_000)
	public void expireUnpaidOrders() {
		LocalDateTime deadline = LocalDateTime.now().minus(PAYMENT_TIMEOUT);
		List<Long> orderIds = orderService.findExpiredOrderIdList(deadline, BATCH_SIZE);
		for (Long orderId : orderIds) {
			try {
				if (isPaidAtPortOne(orderId)) {
					continue; // 결제가 확인돼서 주문이 PAID가 됨
				}
				orderExpirationProcessor.expire(orderId);
			} catch (Exception e) {
				log.error("주문 만료 처리 실패 orderId={}", orderId, e);
			}
		}
	}

	// PortOne에서 실제로 결제됐는지 확인하고, 결제됐으면 승인 처리
	// 결제 기록이 없거나 승인할 수 없는 결제면 만료 진행
	private boolean isPaidAtPortOne(Long orderId) {
		Payment payment = paymentService.findPaymentByOrderId(orderId);
		try {
			return paymentConfirmer.confirm(payment.getPortonePaymentId()).isSuccess();
		} catch (BusinessException e) {
			// 자동 취소에 실패한 결제도 승인할 수 없으므로 만료해서 재고와 쿠폰을 돌려준다 (취소 실패는 로그를 보고 직접 확인)
			if (e.getErrorCode() == PaymentErrorCode.PAYMENT_NOT_FOUND
				|| e.getErrorCode() == PaymentErrorCode.PAYMENT_CANCEL_FAILED) {
				return false;
			}
			throw e; // PortOne 장애 -> 건너뜀
		}
	}
}
