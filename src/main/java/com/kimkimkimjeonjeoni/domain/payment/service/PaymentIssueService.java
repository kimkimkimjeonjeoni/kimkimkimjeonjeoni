package com.kimkimkimjeonjeoni.domain.payment.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;
import com.kimkimkimjeonjeoni.domain.payment.repository.PaymentIssueRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentIssueService {

	private final PaymentIssueRepository paymentIssueRepository;

	// 기능 : 자동 취소 실패 기록
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordAutoCancelFailure(String portonePaymentId, long amount, String reason,
		String idempotencyKey, String lastError) {
		LocalDateTime now = LocalDateTime.now();
		paymentIssueRepository.findByIdempotencyKey(idempotencyKey)
			.ifPresentOrElse(
				issue -> issue.recordFailure(lastError, now),
				() -> paymentIssueRepository.save(
					PaymentIssue.autoCancelFailed(portonePaymentId, amount, reason, idempotencyKey, lastError, now)));
	}

	// 기능 : 결과를 확인하지 못한 환불 기록
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordRefundUnconfirmed(Long orderId, String portonePaymentId, long amount, String reason,
		String idempotencyKey, String claimRequest, String lastError) {
		LocalDateTime now = LocalDateTime.now();
		paymentIssueRepository.findByIdempotencyKey(idempotencyKey)
			.ifPresentOrElse(
				issue -> issue.recordFailure(lastError, now),
				() -> paymentIssueRepository.save(
					PaymentIssue.refundUnconfirmed(orderId, portonePaymentId, amount, reason, idempotencyKey,
						claimRequest, lastError, now)));
	}

	// 기능 : 같은 작업이 성공하면 이슈를 닫는다
	@Transactional
	public void resolve(String idempotencyKey) {
		paymentIssueRepository.findByIdempotencyKey(idempotencyKey)
			.ifPresent(issue -> issue.resolve(LocalDateTime.now()));
	}

	// 기능:  자동 재시도 대상 조회
	public List<PaymentIssue> findRetryableIssueList(PaymentIssueType type, long afterId, int limit) {
		return paymentIssueRepository.findRetryableList(
			type, PaymentIssueStatus.OPEN, PaymentIssue.MAX_AUTO_ATTEMPTS, afterId, Limit.of(limit));
	}

	// 재시도 실패 기록
	@Transactional
	public void recordRetryFailure(Long issueId, String lastError) {
		paymentIssueRepository.findById(issueId)
			.ifPresent(issue -> issue.recordFailure(lastError, LocalDateTime.now()));
	}

	// 기능 : 같은 작업의 이슈가 열려 있는지
	public boolean isOpen(String idempotencyKey) {
		return paymentIssueRepository.existsByIdempotencyKeyAndStatus(idempotencyKey, PaymentIssueStatus.OPEN);
	}

	// 기능 : 이 주문에 확인 중인 환불이 있는지
	public boolean hasUnconfirmedRefund(Long orderId) {
		return paymentIssueRepository.existsByOrderIdAndTypeAndStatus(
			orderId, PaymentIssueType.REFUND_UNCONFIRMED, PaymentIssueStatus.OPEN);
	}

	// 기능 : 이 주문에 다른 작업의 확인 중인 환불이 있는지
	@Transactional(readOnly = true)
	public boolean hasOtherUnconfirmedRefund(Long orderId, String idempotencyKey) {
		return paymentIssueRepository.existsByOrderIdAndTypeAndStatusAndIdempotencyKeyNot(
			orderId, PaymentIssueType.REFUND_UNCONFIRMED, PaymentIssueStatus.OPEN, idempotencyKey);
	}
}
