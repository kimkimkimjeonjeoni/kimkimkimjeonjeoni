package com.kimkimkimjeonjeoni.domain.payment.port;

import java.time.LocalDateTime;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentGatewayInfo {
	private static final String STATUS_PAID = "PAID";
	private static final String STATUS_CANCELLED = "CANCELLED";
	private static final String STATUS_PARTIAL_CANCELLED = "PARTIAL_CANCELLED";
	private static final String CURRENCY_KRW = "KRW";

	private final String portonePaymentId;
	private final String status;
	private final long amount;
	private final long cancelledAmount;
	private final String currency;
	private final String method;
	private final LocalDateTime paidAt;

	public static PaymentGatewayInfo of(String portonePaymentId, String status, long amount, long cancelledAmount,
		String currency, String method, LocalDateTime paidAt) {
		return new PaymentGatewayInfo(portonePaymentId, status, amount, cancelledAmount, currency, method, paidAt);
	}

	public boolean isKrw() {
		return CURRENCY_KRW.equals(currency);
	}

	public boolean isPaid() {
		return STATUS_PAID.equals(status);
	}

	public boolean isCancelled() {
		return STATUS_CANCELLED.equals(status);
	}

	public boolean isPartialCancelled() {
		return STATUS_PARTIAL_CANCELLED.equals(status);
	}

	public boolean hasRemainingAmount() {
		return cancelledAmount > 0 && amount > cancelledAmount;
	}

	public long getRemainingAmount() {
		return amount - cancelledAmount;
	}
}
