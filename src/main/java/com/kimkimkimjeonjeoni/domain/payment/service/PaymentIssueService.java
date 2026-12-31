package com.kimkimkimjeonjeoni.domain.payment.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentIssueResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;
import com.kimkimkimjeonjeoni.domain.payment.repository.PaymentIssueRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentIssueService {

	private final OrderService orderService;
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
				issue -> {
					if (issue.isOpen()) {
						issue.recordFailure(lastError, now);
					} else {
						issue.reopen(claimRequest, lastError, now);
					}
				},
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

	// 기능 : PortOne 이 거절한 환불의 이슈를 닫는다 (환불 트랜잭션은 롤백되므로 따로 커밋)
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void closeRefused(String idempotencyKey) {
		paymentIssueRepository.findByIdempotencyKey(idempotencyKey)
			.ifPresent(issue -> issue.closeRefused(LocalDateTime.now()));
	}

	// 기능 : 결제 이슈 목록 조회 (관리자)
	public PageResponse<PaymentIssueResponse> findPaymentIssueList(PaymentIssueStatus status, Pageable pageable) {
		return PageResponse.from(paymentIssueRepository.findAllByStatus(status, pageable), PaymentIssueResponse::from);
	}

	// 기능 : 이슈 조회
	public PaymentIssue findIssue(Long issueId) {
		return paymentIssueRepository.findById(issueId)
			.orElseThrow(() -> new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_NOT_FOUND));
	}

	// 기능 : 열려 있는 이슈 조회
	public PaymentIssue findOpenIssue(Long issueId) {
		PaymentIssue issue = findIssue(issueId);
		if (!issue.isOpen()) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_ALREADY_CLOSED);
		}
		return issue;
	}

	// 기능 : 관리자가 이슈를 닫는다
	// 잠금을 기다리는 동안 바뀐 이슈를 읽도록 READ_COMMITTED 사용
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public PaymentIssueResponse updateIssueResolved(Long issueId, long checkedVersion, String memo) {
		paymentIssueRepository.findOrderIdById(issueId).ifPresent(orderService::findOrderForUpdate);
		PaymentIssue issue = paymentIssueRepository.findByIdForUpdate(issueId)
			.orElseThrow(() -> new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_NOT_FOUND));
		if (!issue.isOpen()) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_ALREADY_CLOSED);
		}

		// 확인한 뒤 재시도 등으로 이슈가 바뀌었으면 닫지 않는다 (그사이 환불됐을 수 있음)
		if (issue.getVersion() != checkedVersion) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_CHANGED);
		}
		issue.closeByAdmin(memo, LocalDateTime.now());
		return PaymentIssueResponse.from(issue);
	}

	// 기능:  자동 재시도 대상 조회
	public List<PaymentIssue> findRetryableIssueList(PaymentIssueType type, long afterId, int limit) {
		return paymentIssueRepository.findRetryableList(
			type, PaymentIssueStatus.OPEN, PaymentIssue.MAX_AUTO_ATTEMPTS, afterId, Limit.of(limit));
	}

	// 재시도 실패 기록 (이슈를 잠근 뒤 확인해, 그사이 닫힌 이슈는 다시 열지 않는다)
	@Transactional
	public void recordRetryFailure(Long issueId, String lastError) {
		paymentIssueRepository.findByIdForUpdate(issueId)
			.filter(PaymentIssue::isOpen)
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

	// 기능 : 이슈의 주문 ID
	public Long findIssueOrderId(Long issueId) {
		return paymentIssueRepository.findOrderIdById(issueId)
			.orElseThrow(() -> new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_NOT_RETRYABLE));
	}

	// 기능 : 다시 실행할 클레임 요청
	@Transactional(propagation = Propagation.MANDATORY)
	public String findReplayRequest(Long issueId) {
		PaymentIssue issue = findOpenIssue(issueId);
		if (issue.getClaimRequest() == null) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_NOT_RETRYABLE);
		}
		return issue.getClaimRequest();
	}
}
