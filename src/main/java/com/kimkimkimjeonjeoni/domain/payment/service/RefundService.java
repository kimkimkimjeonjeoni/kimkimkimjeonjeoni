package com.kimkimkimjeonjeoni.domain.payment.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.entity.Refund;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.repository.RefundRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefundService {

	private final PaymentService paymentService;
	private final PaymentGateway paymentGateway;
	private final RefundRepository refundRepository;

	// 기능 : 결제 부분 환불
	@Transactional(propagation = Propagation.MANDATORY)
	public void refund(Long orderId, Long claimId, long amount, String reason, LocalDateTime now) {
		if (amount == 0) {
			return;
		}

		// 1. 결제 조회
		Payment payment = paymentService.findPaymentByOrderIdForUpdate(orderId);

		// 2. 남은 취소 금액 비교
		long cancellableAmount = payment.getAmount() - payment.getCancelledAmount();
		if (amount > cancellableAmount) {
			throw new BusinessException(PaymentErrorCode.INVALID_PAYMENT_AMOUNT);
		}

		// 3. 결제에 반영하고 DB 에 먼저 보낸다 (DB 오류가 있으면 환불 전에 롤백)
		String idempotencyKey = createIdempotencyKey(payment, amount);
		payment.cancel(amount);
		refundRepository.flush();

		// 4. PortOne 취소 요청
		PaymentGatewayCancelInfo cancelInfo = paymentGateway.cancelPayment(payment.getPortonePaymentId(), amount,
			cancellableAmount, reason, idempotencyKey);
		if (cancelInfo.isFailed()) {
			throw new BusinessException(PaymentErrorCode.REFUND_FAILED);
		}
		if (!cancelInfo.isAccepted()) { // 응답 받지 못함 -> 롤백 (다시 시도하면 같은 멱등성 키로 결과를 확인)
			throw new BusinessException(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);
		}

		// 5. 환불 기록
		refundRepository.save(
			Refund.create(payment.getId(), claimId, amount, cancelInfo.getCancellationId(), now));
	}

	private String createIdempotencyKey(Payment payment, long amount) {
		return "refund-" + payment.getPortonePaymentId() + "-" + payment.getCancelledAmount() + "-" + amount;
	}
}
