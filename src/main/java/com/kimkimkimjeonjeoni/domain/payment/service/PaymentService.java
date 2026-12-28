package com.kimkimkimjeonjeoni.domain.payment.service;

import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.domain.payment.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentService {
	private final PaymentRepository paymentRepository;

	// 기능 : 결제 생성
	// @Transactional
	// public Payment createPayment(Long orderId, long amount) {
	// 	Payment payment = Payment.create(orderId, amount);
	// 	return paymentRepository.save(payment);
	// }
}
