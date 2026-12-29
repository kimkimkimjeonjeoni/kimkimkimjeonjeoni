package com.kimkimkimjeonjeoni.domain.payment.facade;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmResult;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmer;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentWebhookResult;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentWebhookFacade {

	private final PaymentConfirmer paymentConfirmer;
	private final PaymentService paymentService;
	private final PaymentGateway paymentGateway;

	// 기능 : 결제 완료 이벤트 처리
	public PaymentWebhookResult handlePaid(String portonePaymentId) {
		return confirmPayment(portonePaymentId);
	}

	// 기능 : 취소 이벤트 처리
	public PaymentWebhookResult handleCancelled(String portonePaymentId) {
		Payment payment;
		try {
			payment = paymentService.findPayment(portonePaymentId);
		} catch (BusinessException e) {
			log.warn("우리 결제가 아닌 웹훅: portonePaymentId={}", portonePaymentId);
			return PaymentWebhookResult.NOTHING_TO_APPLY;
		}

		// 승인 전에 취소된 결제
		if (!payment.isApproved()) {
			return confirmPayment(portonePaymentId);
		}

		// 승인 후 취소된 결제
		PaymentGatewayInfo portOnePayment = paymentGateway.findPayment(portonePaymentId);
		if (portOnePayment.getCancelledAmount() <= payment.getCancelledAmount()) {
			return PaymentWebhookResult.NOTHING_TO_APPLY;
		}

		// API 밖에서 취소
		// TODO: 환불 기록(Refund)에 cancellationId 저장 후, 기록에 없는 취소만 외부 취소로 판단
		// TODO: 전체 취소는 환불 API 의 주문 상품 취소를 재사용해서 반영
		log.error("PortOne 외부 취소 감지, 수동 확인 필요: portonePaymentId={}, portOneCancelled={}, ourCancelled={}",
			portonePaymentId, portOnePayment.getCancelledAmount(), payment.getCancelledAmount());
		return PaymentWebhookResult.CHECK_REQUIRED;
	}

	// ======================= Helper =============================

	private PaymentWebhookResult confirmPayment(String portonePaymentId) {
		PaymentConfirmResult result;
		try {
			result = paymentConfirmer.confirm(portonePaymentId);
		} catch (BusinessException e) {
			if (e.getErrorCode() == PaymentErrorCode.PAYMENT_NOT_FOUND) {
				log.warn("우리 결제가 아닌 웹훅: portonePaymentId={}", portonePaymentId);
				return PaymentWebhookResult.NOTHING_TO_APPLY;
			}
			throw e;
		}

		if (result.isSuccess()) {
			return PaymentWebhookResult.APPLIED;
		}
		log.info("웹훅 결제 승인 불가: portonePaymentId={}, errorCode={}", portonePaymentId, result.getErrorCode());
		return result.isCancelRequired() ? PaymentWebhookResult.APPLIED : PaymentWebhookResult.NOTHING_TO_APPLY;
	}
}
