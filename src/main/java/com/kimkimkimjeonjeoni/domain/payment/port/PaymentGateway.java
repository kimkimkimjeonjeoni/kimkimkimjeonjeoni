package com.kimkimkimjeonjeoni.domain.payment.port;

public interface PaymentGateway {

	// 결제 단건 조회
	PaymentGatewayInfo findPayment(String portonePaymentId);

	// 결제 취소
	PaymentGatewayCancelInfo cancelPayment(String portonePaymentId, long amount, long currentCancellableAmount,
		String reason, String idempotencyKey);
}
