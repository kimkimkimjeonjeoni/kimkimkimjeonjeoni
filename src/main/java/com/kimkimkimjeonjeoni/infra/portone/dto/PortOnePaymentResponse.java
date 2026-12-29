package com.kimkimkimjeonjeoni.infra.portone.dto;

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

	// 결제 완료 전에는 금액 정보가 없을 수 있음
	public long getTotalAmount() {
		return amount == null ? 0 : amount.getTotal();
	}

	@Getter
	@NoArgsConstructor
	public static class Amount {
		private long total;
	}

	@Getter
	@NoArgsConstructor
	public static class Method {
		private String type; // PaymentMethodCard, PaymentMethodEasyPay ...
	}
}
