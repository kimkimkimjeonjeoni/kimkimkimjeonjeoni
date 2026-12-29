package com.kimkimkimjeonjeoni.domain.payment.facade;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentConfirmRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayCancelInfo;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.processor.PaymentConfirmResult;
import com.kimkimkimjeonjeoni.domain.payment.processor.PaymentProcessor;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentFacade {

	private final PaymentGateway paymentGateway;
	private final PaymentProcessor paymentProcessor;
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
		if (payment.isPaid()) {
			return PaymentConfirmResponse.of(order, payment);
		}

		// 4. PortOne 결제 조회
		PaymentGatewayInfo portOnePayment = paymentGateway.findPayment(request.getPortonePaymentId());

		// 5. 결제 처리
		PaymentConfirmResult result = paymentProcessor.confirm(request.getPortonePaymentId(), portOnePayment);

		// 6. 돈이 나갔는데 승인할 수 없는 경우 -> PortOne 전액 취소
		if (result.isCancelRequired()) {
			PaymentGatewayCancelInfo cancelInfo = paymentGateway.cancelPayment(request.getPortonePaymentId(),
				result.getCancelAmount(),
				result.getCancelAmount(), result.getCancelReason(), "confirm-cancel-" + request.getPortonePaymentId());

			if (!cancelInfo.isAccepted()) {
				log.error(
					"PortOne 자동 취소 미확인, 수동 확인 필요: orderId={}, portonePaymentId={}, amount={}, status={}, reason={}",
					order.getId(), request.getPortonePaymentId(), result.getCancelAmount(), cancelInfo.getStatus(),
					result.getCancelReason());
				throw new BusinessException(PaymentErrorCode.PAYMENT_CANCEL_FAILED);
			}

			// TODO -> refund 테이블에 기록
		}
		if (!result.isSuccess()) {
			throw new BusinessException(result.getErrorCode());
		}

		return result.getResponse();
	}
}
