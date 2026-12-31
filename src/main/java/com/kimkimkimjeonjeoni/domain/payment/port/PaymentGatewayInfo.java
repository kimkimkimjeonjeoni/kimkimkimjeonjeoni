package com.kimkimkimjeonjeoni.domain.payment.port;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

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
	private static final String STATUS_SUCCEEDED = "SUCCEEDED";
	private static final String STATUS_REQUESTED = "REQUESTED";

	private final String portonePaymentId;
	private final String status;
	private final long amount;
	private final long cancelledAmount;
	private final String currency;
	private final String method;
	private final LocalDateTime paidAt;

	private final List<Cancellation> cancellations;

	public static PaymentGatewayInfo of(String portonePaymentId, String status, long amount, long cancelledAmount,
		String currency, String method, LocalDateTime paidAt) {
		return new PaymentGatewayInfo(portonePaymentId, status, amount, cancelledAmount, currency, method, paidAt,
			List.of());
	}

	public static PaymentGatewayInfo of(String portonePaymentId, String status, long amount, long cancelledAmount,
		String currency, String method, LocalDateTime paidAt, List<Cancellation> cancellations) {
		return new PaymentGatewayInfo(portonePaymentId, status, amount, cancelledAmount, currency, method, paidAt,
			cancellations);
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

	// 아직 처리 중인 취소가 있는지
	public boolean hasPendingCancellation() {
		return cancellations.stream().anyMatch(Cancellation::isRequested);
	}

	public String findCancellationId(long amount, Collection<String> recordedIds) {
		return cancellations.stream()
			.filter(cancellation -> cancellation.isSucceeded() && cancellation.getAmount() == amount
				&& !recordedIds.contains(cancellation.getId()))
			.map(Cancellation::getId)
			.findFirst()
			.orElse(null);
	}

	@Getter
	@RequiredArgsConstructor(staticName = "of")
	public static class Cancellation {
		private final String id;
		private final String status;
		private final long amount;

		public boolean isSucceeded() {
			return STATUS_SUCCEEDED.equals(status);
		}

		public boolean isRequested() {
			return STATUS_REQUESTED.equals(status);
		}
	}
}
