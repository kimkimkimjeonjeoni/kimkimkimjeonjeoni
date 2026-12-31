package com.kimkimkimjeonjeoni.infra.portone.dto;

import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PortOnePaymentResponse {
	private String id;
	private String status;
	private Amount amount;
	private String currency;
	private Method method;
	private String paidAt;

	private List<Cancellation> cancellations;

	// 결제 완료 전에는 금액 정보가 없을 수 있음
	public long getTotalAmount() {
		return amount == null ? 0 : amount.getTotal();
	}

	public long getCancelledAmount() {
		return amount == null ? 0 : amount.getCancelled();
	}

	public List<Cancellation> getCancellations() {
		return cancellations == null ? List.of() : cancellations;
	}

	@Getter
	@NoArgsConstructor
	public static class Amount {
		private long total;
		private long cancelled;
	}

	@Getter
	@NoArgsConstructor
	public static class Method {
		private String type; // PaymentMethodCard, PaymentMethodEasyPay ...
	}

	@Getter
	@NoArgsConstructor
	public static class Cancellation {
		private String id;
		private String status; // SUCCEEDED / REQUESTED / FAILED
		private long totalAmount;
	}
}
