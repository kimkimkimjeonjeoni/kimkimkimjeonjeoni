package com.kimkimkimjeonjeoni.domain.payment.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.common.util.NumberGenUtil;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "payments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true)
	private Long orderId;

	@Column(nullable = false, unique = true, length = 100)
	private String portonePaymentId;

	@Column(nullable = false)
	private long amount;

	@Column(nullable = false)
	private long cancelledAmount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PaymentStatus status;

	@Column(length = 30)
	private String method;

	private LocalDateTime paidAt;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Payment(Long orderId, String portonePaymentId, long amount) {
		this.orderId = orderId;
		this.portonePaymentId = portonePaymentId;
		this.amount = amount;
		this.cancelledAmount = 0L;
		this.status = PaymentStatus.READY;
		validate();
	}

	public static Payment create(Long orderId, long amount) {
		return Payment.builder()
			.orderId(orderId)
			.portonePaymentId(NumberGenUtil.generatePortonePaymentId())
			.amount(amount)
			.build();
	}

	public boolean isPaid() {
		return status == PaymentStatus.PAID;
	}

	public boolean isApproved() {
		return status == PaymentStatus.PAID
			|| status == PaymentStatus.PARTIALLY_CANCELLED
			|| status == PaymentStatus.CANCELLED;
	}

	public boolean isReady() {
		return status == PaymentStatus.READY;
	}

	// 결제 승인
	public void markPaid(LocalDateTime paidAt, String method) {
		validateTransition(PaymentStatus.PAID);
		this.status = PaymentStatus.PAID;
		this.paidAt = paidAt;
		this.method = method;
	}

	// 결제 실패 (READY -> FAILED)
	public void markFailed() {
		if (status == PaymentStatus.FAILED) {
			return;
		}
		validateTransition(PaymentStatus.FAILED);
		this.status = PaymentStatus.FAILED;
	}

	// 결제 환불
	public void cancel(long amount) {
		if (amount <= 0 || cancelledAmount + amount > this.amount) {
			throw new BusinessException(PaymentErrorCode.INVALID_PAYMENT_AMOUNT);
		}
		PaymentStatus next = (cancelledAmount + amount == this.amount)
			? PaymentStatus.CANCELLED : PaymentStatus.PARTIALLY_CANCELLED;
		validateTransition(next);
		this.cancelledAmount += amount;
		this.status = next;
	}

	// ================================== Helper ====================================

	private void validate() {
		if (orderId == null || portonePaymentId == null) {
			throw new BusinessException(PaymentErrorCode.INVALID_PAYMENT);
		}
		if (amount <= 0) {
			throw new BusinessException(PaymentErrorCode.INVALID_PAYMENT_AMOUNT);
		}
	}

	private void validateTransition(PaymentStatus target) {
		if (!status.canTransitionTo(target)) {
			throw new BusinessException(PaymentErrorCode.INVALID_PAYMENT_STATUS);
		}
	}
}
