package com.kimkimkimjeonjeoni.domain.payment.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "refunds",
	uniqueConstraints = @UniqueConstraint(name = "uk_refund_claim", columnNames = "claim_id"),
	indexes = @Index(name = "idx_refund_payment_id", columnList = "payment_id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Refund {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "payment_id", nullable = false)
	private Long paymentId;

	@Column(name = "claim_id", nullable = false)
	private Long claimId;

	@Column(nullable = false)
	private long amount;

	@Column(nullable = false, length = 100)
	private String portoneCancelId;

	@Column(nullable = false)
	private LocalDateTime refundedAt;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Refund(Long paymentId, Long claimId, long amount, String portoneCancelId, LocalDateTime refundedAt) {
		this.paymentId = paymentId;
		this.claimId = claimId;
		this.amount = amount;
		this.portoneCancelId = portoneCancelId;
		this.refundedAt = refundedAt;
		validate();
	}

	public static Refund create(Long paymentId, Long claimId, long amount, String portoneCancelId,
		LocalDateTime refundedAt) {
		return Refund.builder()
			.paymentId(paymentId)
			.claimId(claimId)
			.amount(amount)
			.portoneCancelId(portoneCancelId)
			.refundedAt(refundedAt)
			.build();
	}

	// =============================== Helper ======================================

	private void validate() {
		if (paymentId == null || claimId == null || refundedAt == null
			|| portoneCancelId == null || portoneCancelId.isBlank()) {
			throw new BusinessException(PaymentErrorCode.INVALID_REFUND);
		}
		if (amount <= 0) {
			throw new BusinessException(PaymentErrorCode.INVALID_REFUND);
		}
	}
}
