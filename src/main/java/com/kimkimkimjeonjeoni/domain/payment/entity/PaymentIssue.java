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
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "payment_issues",
	uniqueConstraints = @UniqueConstraint(name = "uk_payment_issue_idempotency_key", columnNames = "idempotency_key"),
	indexes = {
		@Index(name = "idx_payment_issue_status", columnList = "status, id"),
		@Index(name = "idx_payment_issue_order", columnList = "order_id, status")})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentIssue {

	public static final int MAX_AUTO_ATTEMPTS = 5;
	private static final int MAX_ERROR_LENGTH = 500;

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

	@Column(name = "order_id")
	private Long orderId;

	@Column(nullable = false)
	private long amount;

	@Column(nullable = false, length = 200)
	private String reason;

	@Column(nullable = false, length = 256)
	private String idempotencyKey;

	@Column(columnDefinition = "TEXT")
	private String claimRequest;

	@Column(nullable = false)
	private int attemptCount;

	@Column(length = 500)
	private String lastError;

	@Column(nullable = false)
	private LocalDateTime lastAttemptedAt;

	private LocalDateTime resolvedAt;

	@Version
	@Column(nullable = false)
	private long version;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private PaymentIssue(PaymentIssueType type, Long orderId, String portonePaymentId, long amount, String reason,
		String idempotencyKey, String claimRequest, String lastError, LocalDateTime now) {
		this.type = type;
		this.status = PaymentIssueStatus.OPEN;
		this.orderId = orderId;
		this.portonePaymentId = portonePaymentId;
		this.amount = amount;
		this.reason = reason;
		this.idempotencyKey = idempotencyKey;
		this.claimRequest = claimRequest;
		this.attemptCount = 1;
		this.lastError = truncate(lastError);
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

	public static PaymentIssue refundUnconfirmed(Long orderId, String portonePaymentId, long amount, String reason,
		String idempotencyKey, String claimRequest, String lastError, LocalDateTime now) {
		return PaymentIssue.builder()
			.type(PaymentIssueType.REFUND_UNCONFIRMED)
			.orderId(orderId)
			.portonePaymentId(portonePaymentId)
			.amount(amount)
			.reason(reason)
			.idempotencyKey(idempotencyKey)
			.claimRequest(claimRequest)
			.lastError(lastError)
			.now(now)
			.build();
	}

	// 다시 실패
	public void recordFailure(String lastError, LocalDateTime now) {
		this.status = PaymentIssueStatus.OPEN;
		this.attemptCount++;
		this.lastError = truncate(lastError);
		this.lastAttemptedAt = now;
		this.resolvedAt = null;
	}

	// 닫힌 이슈와 같은 환불이 다시 확인되지 않음 (새 요청이므로 요청 내용과 시도 횟수를 새로 시작)
	public void reopen(String claimRequest, String lastError, LocalDateTime now) {
		this.claimRequest = claimRequest;
		this.attemptCount = 0;
		recordFailure(lastError, now);
	}

	// PortOne 이 거절해 환불되지 않은 것이 확인됨
	public void closeRefused(LocalDateTime now) {
		this.lastError = "PortOne 이 취소를 거절함 (환불되지 않음)";
		resolve(now);
	}

	// 관리자가 확인하고 닫음 (누가 닫았는지는 관리자 로그에 남는다)
	public void closeByAdmin(String memo, LocalDateTime now) {
		this.lastError = truncate("관리자 확인: " + memo);
		resolve(now);
	}

	// 다시 실행할 수 있는지 (반품 환불은 판매자가 검수 완료를 다시 처리해야 한다)
	public boolean isRetryable() {
		return isOpen() && (type == PaymentIssueType.AUTO_CANCEL_FAILED || claimRequest != null);
	}

	public boolean isOpen() {
		return status == PaymentIssueStatus.OPEN;
	}

	public void resolve(LocalDateTime now) {
		this.status = PaymentIssueStatus.RESOLVED;
		this.resolvedAt = now;
	}

	public boolean isAutoRetryable() {
		return status == PaymentIssueStatus.OPEN && attemptCount < MAX_AUTO_ATTEMPTS;
	}

	// ================================= Helper =======================================

	private static String truncate(String error) {
		if (error == null || error.length() <= MAX_ERROR_LENGTH) {
			return error;
		}
		return error.substring(0, MAX_ERROR_LENGTH);
	}
}
