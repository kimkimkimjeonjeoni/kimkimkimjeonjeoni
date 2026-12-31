package com.kimkimkimjeonjeoni.domain.payment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentService {
	private final PaymentRepository paymentRepository;

	// 기능 : 결제 생성
	@Transactional
	public Payment createPayment(Long orderId, long amount) {
		Payment payment = Payment.create(orderId, amount);
		return paymentRepository.save(payment);
	}

	// 기능 : 주문의 결제 조회
	public Payment findPaymentByOrderId(Long orderId) {
		return paymentRepository.findByOrderId(orderId).orElseThrow(
			() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND));
	}

	// 기능 : 주문의 결제 조회 (비관적 락)
	@Transactional(propagation = Propagation.MANDATORY)
	public Payment findPaymentByOrderIdForUpdate(Long orderId) {
		return paymentRepository.findByOrderIdForUpdate(orderId).orElseThrow(
			() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND));
	}

	// 기능 : 결제 조회 (확인/웹훅)
	public Payment findPayment(String portonePaymentId) {
		return paymentRepository.findByPortonePaymentId(portonePaymentId).orElseThrow(
			() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND));
	}

	// 기능 : 결제 조회 (비관적 락)
	@Transactional(propagation = Propagation.MANDATORY)
	public Payment findPaymentForUpdate(String portonePaymentId) {
		return paymentRepository.findByPortonePaymentIdForUpdate(portonePaymentId).orElseThrow(
			() -> new BusinessException(PaymentErrorCode.PAYMENT_NOT_FOUND));
	}

	// 기능 : PortOne 의 취소 금액이 우리 기록보다 큰지
	@Transactional
	public boolean hasUnknownCancel(String portonePaymentId, long portOneCancelledAmount) {
		Payment payment = findPaymentForUpdate(portonePaymentId);
		return portOneCancelledAmount > payment.getCancelledAmount();

	}
}
