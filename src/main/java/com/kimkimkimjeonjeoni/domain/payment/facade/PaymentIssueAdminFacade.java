package com.kimkimkimjeonjeoni.domain.payment.facade;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.RefundUnconfirmedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmResult;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmer;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentIssueUpdateRequest;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentIssueResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

// PortOne 응답을 기다리는 동안 DB 연결을 잡지 않도록 트랜잭션을 걸지 않는다
@Component
@RequiredArgsConstructor
public class PaymentIssueAdminFacade {

	private final PaymentIssueService paymentIssueService;
	private final PaymentService paymentService;
	private final PaymentGateway paymentGateway;
	private final PaymentConfirmer paymentConfirmer;
	private final ClaimService claimService;
	private final ObjectMapper objectMapper;

	// 기능 : 결제 이슈 목록 조회
	public PageResponse<PaymentIssueResponse> findPaymentIssueList(PaymentIssueStatus status, Pageable pageable) {
		return paymentIssueService.findPaymentIssueList(status, pageable);
	}

	// 기능 : 결제 이슈 상태 변경 (닫기)
	public PaymentIssueResponse updatePaymentIssue(Long issueId, PaymentIssueUpdateRequest request) {
		PaymentIssue issue = paymentIssueService.findOpenIssue(issueId);
		long checkedVersion = issue.getVersion(); // 이 시점 이후 바뀌면 닫지 않음

		// PortOne 조회는 잠금 밖에서 (바뀌었는지는 잠근 뒤 버전으로 확인)
		if (!request.isForce() && !isSettled(issue)) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_UNSETTLED);
		}
		return paymentIssueService.updateIssueResolved(issueId, checkedVersion, request.getMemo());
	}

	// 기능 : 결제 이슈 다시 시도 (자동 재시도 횟수를 다 쓴 이슈도 가능)
	public PaymentIssueResponse retryPaymentIssue(Long issueId) {
		PaymentIssue issue = paymentIssueService.findOpenIssue(issueId);
		if (!issue.isRetryable()) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_NOT_RETRYABLE);
		}
		try {
			if (issue.getType() == PaymentIssueType.AUTO_CANCEL_FAILED) {
				retryAutoCancel(issue);
			} else {
				retryRefund(issue);
			}
		} catch (BusinessException e) {
			throw toAdminException(e);
		}
		return PaymentIssueResponse.from(paymentIssueService.findIssue(issueId));
	}

	// ======================= Helper =============================

	// 승인할 수 없는 결제를 다시 확인해 취소한다 (이미 취소됐으면 다시 취소하지 않음)
	private void retryAutoCancel(PaymentIssue issue) {
		PaymentConfirmResult result = paymentConfirmer.confirm(issue.getPortonePaymentId());
		if (!result.isCancelRequired() && result.getErrorCode() != PaymentErrorCode.PAYMENT_ALREADY_CANCELLED) {
			throw new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_UNSETTLED);
		}
		paymentIssueService.resolve(issue.getIdempotencyKey());
	}

	// 처음 요청 그대로 다시 실행
	private void retryRefund(PaymentIssue issue) {
		try {
			claimService.replayClaim(issue.getId());
		} catch (RefundUnconfirmedException e) {
			throw e; // 이슈에 이미 기록됨
		} catch (BusinessException e) {
			if (e.getErrorCode() != PaymentErrorCode.PAYMENT_GATEWAY_ERROR
				&& e.getErrorCode() != PaymentErrorCode.PAYMENT_ISSUE_ALREADY_CLOSED) {
				paymentIssueService.recordRetryFailure(issue.getId(), e.getMessage());
			}
			throw e;
		}
	}

	// 고객에게 보여주는 오류를 관리자용으로 바꾼다
	private BusinessException toAdminException(BusinessException exception) {
		if (exception.getErrorCode() == PaymentErrorCode.REFUND_FAILED) {
			return new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_REFUSED);
		}
		if (exception.getErrorCode() == PaymentErrorCode.PAYMENT_CHECK_REQUIRED
			|| exception.getErrorCode() == PaymentErrorCode.PAYMENT_CANCEL_FAILED) {
			return new BusinessException(PaymentErrorCode.PAYMENT_ISSUE_RETRY_FAILED);
		}
		return exception;
	}

	// 닫아도 되는지: 자동 취소는 PortOne 에서 전부 취소됐는지, 환불은 취소 금액이 우리 기록과 같은지
	private boolean isSettled(PaymentIssue issue) {
		PaymentGatewayInfo info = paymentGateway.findPayment(issue.getPortonePaymentId());
		if (issue.getType() == PaymentIssueType.AUTO_CANCEL_FAILED) {
			return info.isCancelled();
		}
		long recordedAmount = paymentService.findPayment(issue.getPortonePaymentId()).getCancelledAmount();
		return info.getCancelledAmount() == recordedAmount && !info.hasPendingCancellation();
	}
}
