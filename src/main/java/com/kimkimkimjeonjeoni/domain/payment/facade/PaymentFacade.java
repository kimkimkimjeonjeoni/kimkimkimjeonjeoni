package com.kimkimkimjeonjeoni.domain.payment.facade;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmResult;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmer;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentConfirmRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PaymentFacade {

	private final PaymentConfirmer paymentConfirmer;
	private final PaymentService paymentService;
	private final OrderService orderService;

	// 결제 승인 API
	public PaymentConfirmResponse confirmPayment(Long customerId, PaymentConfirmRequest request) {

		// 1. 결제 및 주문 조회
		Payment payment = paymentService.findPayment(request.getPortonePaymentId());
		Order order = orderService.findMyOrder(customerId, request.getOrderId());

		// 2. 주문 검증
		if (!payment.getOrderId().equals(order.getId())) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND);
		}

		// 3. 이미 처리된 결제면 바로 반환
		if (payment.isApproved()) {
			return PaymentConfirmResponse.of(order, payment);
		}

		// 4. PortOne 결제 확인 (승인 X -> 자동 취소)
		PaymentConfirmResult result = paymentConfirmer.confirm(request.getPortonePaymentId());
		if (!result.isSuccess()) {
			throw new BusinessException(result.getErrorCode());
		}

		return result.getResponse();
	}
}
