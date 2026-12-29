package com.kimkimkimjeonjeoni.domain.payment.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentConfirmResponse {
	private final Long orderId;
	private final String orderNumber;
	private final long amount;
	private final PaymentStatus status;
	private final LocalDateTime paidAt;

	public static PaymentConfirmResponse of(Order order, Payment payment) {
		return new PaymentConfirmResponse(
			order.getId(),
			order.getOrderNumber(),
			payment.getAmount(),
			payment.getStatus(),
			payment.getPaidAt());
	}
}
