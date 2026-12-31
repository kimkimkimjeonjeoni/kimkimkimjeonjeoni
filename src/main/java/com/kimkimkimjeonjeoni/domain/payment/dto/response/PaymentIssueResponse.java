package com.kimkimkimjeonjeoni.domain.payment.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentIssueResponse {
	private final Long id;
	private final PaymentIssueType type;
	private final PaymentIssueStatus status;
	private final Long orderId;
	private final String portonePaymentId;
	private final long amount;
	private final String reason;
	private final int attemptCount;
	private final String lastError;
	private final boolean retryable;
	private final LocalDateTime lastAttemptedAt;
	private final LocalDateTime createdAt;
	private final LocalDateTime resolvedAt;

	public static PaymentIssueResponse from(PaymentIssue issue) {
		return new PaymentIssueResponse(
			issue.getId(),
			issue.getType(),
			issue.getStatus(),
			issue.getOrderId(),
			issue.getPortonePaymentId(),
			issue.getAmount(),
			issue.getReason(),
			issue.getAttemptCount(),
			issue.getLastError(),
			issue.isRetryable(),
			issue.getLastAttemptedAt(),
			issue.getCreatedAt(),
			issue.getResolvedAt());
	}
}
