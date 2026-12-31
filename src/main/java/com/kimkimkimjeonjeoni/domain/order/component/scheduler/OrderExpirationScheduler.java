package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.AutoCancelUnrecordedException;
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

	private static final int MAX_CONSECUTIVE_GATEWAY_FAILURES = 5;
	private static final Duration PAYMENT_TIMEOUT = Duration.ofMinutes(30);
	private static final int BATCH_SIZE = 100;

	private final OrderService orderService;
	private final PaymentService paymentService;
	private final PaymentConfirmer paymentConfirmer;
	private final OrderExpirationProcessor orderExpirationProcessor;

	private Duration maxRunTime = Duration.ofMinutes(8);
	// PortOne 실패나 시간 초과로 멈춘 위치.
	private volatile Long resumeAfterId = 0L;

	// 1분마다 결제 시간이 지난 주문을 만료 처리
	@Scheduled(fixedDelay = 60_000)
	@SchedulerLock(name = "order-expiration", lockAtMostFor = "10m", lockAtLeastFor = "30s")
	public void expireUnpaidOrders() {
		long startedAt = System.nanoTime();
		LocalDateTime deadline = LocalDateTime.now().minus(PAYMENT_TIMEOUT);
		Long afterId = resumeAfterId;
		resumeAfterId = 0L; // 끝까지 처리하면 다음 주기는 처음부터 조회해 실패한 주문을 다시 시도한다
		int consecutiveFailures = 0;
		List<Long> orderIds;

		do {
			orderIds = orderService.findExpiredOrderIdList(deadline, afterId, BATCH_SIZE);
			for (Long orderId : orderIds) {
				try {
					// 결제가 확인되면 주문이 PAID가 되므로 만료하지 않는다
					if (!isPaidAtPortOne(orderId)) {
						orderExpirationProcessor.expire(orderId);
					}
					consecutiveFailures = 0;
				} catch (Exception e) {
					log.error("주문 만료 처리 실패 orderId={}", orderId, e);
					// PortOne 장애가 아닌 주문 자체의 문제는 세지 않는다
					consecutiveFailures = isGatewayError(e) ? consecutiveFailures + 1 : 0;
				}
				afterId = orderId;

				if (consecutiveFailures >= MAX_CONSECUTIVE_GATEWAY_FAILURES) {
					log.warn("PortOne 실패가 {}번 이어져 이번 만료 주기를 멈춥니다", consecutiveFailures);
					resumeAfterId = afterId;
					return;
				}
				if (System.nanoTime() - startedAt >= maxRunTime.toNanos()) {
					log.warn("만료 처리가 {}분을 넘어 이번 주기를 멈춥니다. 다음 주기에 이어서 처리합니다", maxRunTime.toMinutes());
					resumeAfterId = afterId;
					return;
				}
			}
		} while (orderIds.size() == BATCH_SIZE);
	}

	private boolean isGatewayError(Exception exception) {
		return exception instanceof BusinessException businessException
			&& businessException.getErrorCode() == PaymentErrorCode.PAYMENT_GATEWAY_ERROR;
	}

	// PortOne에서 실제로 결제됐는지 확인하고, 결제됐으면 승인 처리
	// 결제 기록이 없거나 승인할 수 없는 결제면 만료 진행
	private boolean isPaidAtPortOne(Long orderId) {
		Payment payment = paymentService.findPaymentByOrderId(orderId);
		try {
			return paymentConfirmer.confirm(payment.getPortonePaymentId()).isSuccess();
		} catch (AutoCancelUnrecordedException e) {
			throw e; // 결제 이슈 기록 실패 -> 결제 대기로 두고 다음 주기에 다시
		} catch (BusinessException e) {
			// 승인할 수 없는 결제의 취소를 확인하지 못함 -> 결제 이슈로 남았으므로 만료해서 재고와 쿠폰을 돌려준다
			if (e.getErrorCode() == PaymentErrorCode.PAYMENT_NOT_FOUND
				|| e.getErrorCode() == PaymentErrorCode.PAYMENT_CANCEL_FAILED
				|| e.getErrorCode() == PaymentErrorCode.PAYMENT_CHECK_REQUIRED) {
				return false;
			}
			throw e; // PortOne 장애 -> 건너뜀
		}
	}
}
