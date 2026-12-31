package com.kimkimkimjeonjeoni.domain.payment.component;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.AutoCancelUnrecordedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentConfirmer {
	private final PaymentGateway paymentGateway;
	private final PaymentProcessor paymentProcessor;
	private final PaymentIssueService paymentIssueService;

	public PaymentConfirmResult confirm(String portonePaymentId) {

		// 1. PortOne 결제 조회
		PaymentGatewayInfo portonePayment = paymentGateway.findPayment(portonePaymentId);

		// 2.  결제 처리 (잠금 + 검증 + 승인)
		PaymentConfirmResult result = paymentProcessor.confirm(portonePaymentId, portonePayment);

		// 3. 돈이 나갔는데 승인할 수 없는 경우 -> PortOne 전액 취소
		if (result.isCancelRequired()) {
			cancel(portonePaymentId, result);
		}
		return result;
	}

	private void cancel(String portonePaymentId, PaymentConfirmResult result) {
		String idempotencyKey = "confirm-cancel-" + portonePaymentId + "-" + result.getCancelAmount();
		PaymentGatewayCancelInfo cancelInfo = paymentGateway.cancelPayment(portonePaymentId,
			result.getCancelAmount(), result.getCancelAmount(), result.getCancelReason(),
			idempotencyKey);

		// 부분 취소된 결제는 남은 금액까지 취소된 것을 확인해야 주문을 만료
		boolean partial = result.getErrorCode() == PaymentErrorCode.PAYMENT_PARTIALLY_CANCELLED;
		if (partial ? !cancelInfo.isSucceeded() : !cancelInfo.isAccepted()) {
			log.error("PortOne 자동 취소 미확인, 수동 확인 필요: portonePaymentId={}, amount={}, status={}, reason={}",
				portonePaymentId, result.getCancelAmount(), cancelInfo.getStatus(), result.getCancelReason());
			PaymentErrorCode errorCode = partial ? PaymentErrorCode.PAYMENT_CHECK_REQUIRED
				: PaymentErrorCode.PAYMENT_CANCEL_FAILED;
			boolean recorded = recordFailure(portonePaymentId, result, idempotencyKey, cancelInfo.getStatus());
			throw recorded ? new BusinessException(errorCode) : new AutoCancelUnrecordedException(errorCode);
		}
		paymentIssueService.resolve(idempotencyKey);
	}

	// 기록에 실패해도 원래 오류(자동 취소 미확인)로 응답한다
	private boolean recordFailure(String portonePaymentId, PaymentConfirmResult result, String idempotencyKey,
		String cancelStatus) {
		try {
			paymentIssueService.recordAutoCancelFailure(portonePaymentId, result.getCancelAmount(),
				result.getCancelReason(), idempotencyKey, "PortOne 자동 취소 미확인: status=" + cancelStatus);
			return true;
		} catch (RuntimeException e) {
			log.error("자동 취소 실패를 결제 이슈로 기록하지 못함: portonePaymentId={}", portonePaymentId, e);
			return false;
		}
	}
}
