package com.kimkimkimjeonjeoni.domain.payment.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "payment_issues",
	uniqueConstraints = @UniqueConstraint(name = "uk_payment_issue_payment_type",
		columnNames = {"portone_payment_id", "type"}),
	indexes = @Index(name = "idx_payment_issue_status", columnList = "status, id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentIssue {

	private static final int MAX_AUTO_ATTEMPTS = 5;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private PaymentIssueType type;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentIssueStatus status;

	@Column(name = "portone_payment_id", nullable = false, length = 100)
	private String portonePaymentId;

	@Column(nullable = false)
	private long amount;

	@Column(nullable = false, length = 200)
	private String reason;

	@Column(nullable = false, length = 256)
	private String idempotencyKey;

	@Column(nullable = false)
	private int attemptCount;

	@Column(length = 500)
	private String lastError;

	@Column(nullable = false)
	private LocalDateTime lastAttemptedAt;

	private LocalDateTime resolvedAt;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private PaymentIssue(PaymentIssueType type, String portonePaymentId, long amount, String reason,
		String idempotencyKey, String lastError, LocalDateTime now) {
		this.type = type;
		this.status = PaymentIssueStatus.OPEN;
		this.portonePaymentId = portonePaymentId;
		this.amount = amount;
		this.reason = reason;
		this.idempotencyKey = idempotencyKey;
		this.attemptCount = 1;
		this.lastError = lastError;
		this.lastAttemptedAt = now;
	}

	public static PaymentIssue autoCancelFailed(String portonePaymentId, long amount, String reason,
		String idempotencyKey, String lastError, LocalDateTime now) {
		return PaymentIssue.builder()
			.type(PaymentIssueType.AUTO_CANCEL_FAILED)
			.portonePaymentId(portonePaymentId)
			.amount(amount)
			.reason(reason)
			.idempotencyKey(idempotencyKey)
			.lastError(lastError)
			.now(now)
			.build();
	}

	// 다시 실패
	public void recordFailure(String lastError, LocalDateTime now) {
		this.status = PaymentIssueStatus.OPEN;
		this.attemptCount++;
		this.lastError = lastError;
		this.lastAttemptedAt = now;
		this.resolvedAt = null;
	}

	public void resolve(LocalDateTime now) {
		this.status = PaymentIssueStatus.RESOLVED;
		this.resolvedAt = now;
	}

	public boolean isAutoRetryable() {
		return status == PaymentIssueStatus.OPEN && attemptCount < MAX_AUTO_ATTEMPTS;
	}
}
