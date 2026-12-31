package com.kimkimkimjeonjeoni.domain.payment.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.RefundUnconfirmedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.entity.Refund;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.repository.RefundRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RefundService {

	private final PaymentService paymentService;
	private final PaymentIssueService paymentIssueService;
	private final PaymentGateway paymentGateway;
	private final RefundRepository refundRepository;

	// 기능 : 결제 부분 환불
	@Transactional(propagation = Propagation.MANDATORY)
	public void refund(Long orderId, Long claimId, String claimKey, long amount, String reason, LocalDateTime now) {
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

		// 3. 결제에 반영하고 DB 에 먼저 보냄
		long cancelledBefore = payment.getCancelledAmount();
		String idempotencyKey = createIdempotencyKey(payment, amount, claimKey);
		if (paymentIssueService.hasOtherUnconfirmedRefund(orderId, idempotencyKey)) {
			throw new BusinessException(PaymentErrorCode.REFUND_CHECKING);
		}
		payment.cancel(amount);
		refundRepository.flush();

		// 4. PortOne 취소 요청
		PaymentGatewayCancelInfo cancelInfo = paymentIssueService.isOpen(idempotencyKey)
			? reconcileCancel(payment, cancelledBefore, amount, cancellableAmount, reason, idempotencyKey)
			: paymentGateway.cancelPayment(payment.getPortonePaymentId(), amount, cancellableAmount, reason,
				idempotencyKey);
		if (cancelInfo.isFailed()) {
			throw new BusinessException(PaymentErrorCode.REFUND_FAILED);
		}
		if (!cancelInfo.isAccepted()) { // 응답 받지 못함 -> 롤백, 호출한 쪽이 결제 이슈로 기록
			throw new RefundUnconfirmedException(payment.getPortonePaymentId(), amount, reason, idempotencyKey);
		}

		// 5. 환불 기록 + 결과를 확인하지 못했던 이슈가 있으면 닫기
		refundRepository.save(
			Refund.create(payment.getId(), claimId, amount, cancelInfo.getCancellationId(), now));
		paymentIssueService.resolve(idempotencyKey);
	}

	// ============================== Helper ===================================

	// 앞선 취소가 PortOne 에서 됐는지 먼저 확인
	private PaymentGatewayCancelInfo reconcileCancel(Payment payment, long cancelledBefore, long amount,
		long cancellableAmount, String reason, String idempotencyKey) {
		PaymentGatewayInfo info = paymentGateway.findPayment(payment.getPortonePaymentId());

		// 처리 중인 취소가 있으면 결과가 나올 때까지 기다림
		if (info.hasPendingCancellation()) {
			return PaymentGatewayCancelInfo.unknown();
		}

		// 아직 취소되지 않음 -> 지금 취소
		if (info.getCancelledAmount() == cancelledBefore) {
			PaymentGatewayCancelInfo cancelInfo = paymentGateway.cancelPayment(payment.getPortonePaymentId(), amount,
				cancellableAmount, reason, idempotencyKey);
			return cancelInfo.isFailed()
				? confirmRefused(payment, cancelledBefore, idempotencyKey, cancelInfo)
				: cancelInfo;
		}

		// 앞선 취소가 됨 -> 다시 요청하지 않고 그 취소 건을 기록
		if (info.getCancelledAmount() == cancelledBefore + amount) {
			String cancellationId = info.findCancellationId(amount,
				refundRepository.findPortoneCancelIdListByPaymentId(payment.getId()));
			return cancellationId == null
				? PaymentGatewayCancelInfo.unknown()
				: PaymentGatewayCancelInfo.succeeded(cancellationId);
		}

		// 그 밖의 금액 (콘솔 취소 등) -> 사람이 확인
		return PaymentGatewayCancelInfo.unknown();
	}

	// PortOne 이 취소를 거절함
	private PaymentGatewayCancelInfo confirmRefused(Payment payment, long cancelledBefore, String idempotencyKey,
		PaymentGatewayCancelInfo refused) {
		PaymentGatewayInfo info = paymentGateway.findPayment(payment.getPortonePaymentId());
		if (info.getCancelledAmount() != cancelledBefore || info.hasPendingCancellation()) {
			return PaymentGatewayCancelInfo.unknown();
		}
		paymentIssueService.closeRefused(idempotencyKey);
		return refused;
	}

	private String createIdempotencyKey(Payment payment, long amount, String claimKey) {
		return "refund-" + payment.getPortonePaymentId() + "-" + payment.getCancelledAmount() + "-" + amount
			+ "-" + claimKey;
	}
}
