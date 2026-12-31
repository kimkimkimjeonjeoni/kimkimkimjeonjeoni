package com.kimkimkimjeonjeoni.common.exception.custom;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;

import lombok.Getter;

@Getter
public class RefundUnconfirmedException extends BusinessException {
	private final String portonePaymentId;
	private final long amount;
	private final String reason;
	private final String idempotencyKey;

	public RefundUnconfirmedException(String portonePaymentId, long amount, String reason, String idempotencyKey) {
		super(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);
		this.portonePaymentId = portonePaymentId;
		this.amount = amount;
		this.reason = reason;
		this.idempotencyKey = idempotencyKey;
	}
}
