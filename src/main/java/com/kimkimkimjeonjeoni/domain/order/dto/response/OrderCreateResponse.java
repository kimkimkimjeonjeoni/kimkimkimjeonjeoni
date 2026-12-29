package com.kimkimkimjeonjeoni.domain.order.dto.response;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderCreateResponse {

	private final Long orderId;
	private final String orderNumber;
	private final String portonePaymentId;
	private final String orderName;
	private final long paymentAmount;

	public static OrderCreateResponse of(Order order, Payment payment) {
		return new OrderCreateResponse(
			order.getId(),
			order.getOrderNumber(),
			payment.getPortonePaymentId(),
			order.getOrderName(),
			payment.getAmount());
	}
}
