package com.kimkimkimjeonjeoni.domain.customer.entity;

import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 구매 실적이 변경될 때마다 한 줄 씩 쌓고, 등급을 계산하거나 검증할 때 읽는다.
 *
 * UNIQUE : (order_id, claim_id)
 * 구매 확정 시 claim_id를 0으로 저장.
 * claim_id를 null로 두면 null 끼리는 중복으로 보지 않아 중복된 값이 들어올 수 있다.
 */
@Getter
@Entity
@Table(
	name = "purchase_histories",
	uniqueConstraints = @UniqueConstraint(
		name = "uk_purchase_history_order_claim", columnNames = {"order_id", "claim_id"}
	)
)
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PurchaseHistory {

	// 구매 확정 행의 claim_id 값 (환불이 아님)
	public static final long NO_CLAIM_ID = 0L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// customer id 참조
	@Column(nullable = false)
	private Long customerId;

	// orderId id 참조
	@Column(nullable = false)
	private Long orderId;

	// 환불이면 클레임 ID, 구매 확정이면 NO_CLAIM_ID(0)
	@Column(nullable = false)
	private Long claimId;

	// 반영 금액 (원). 환불이면 음수
	@Column(nullable = false)
	private long amount;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Builder(access = AccessLevel.PRIVATE)
	private PurchaseHistory(Long customerId, Long orderId, Long claimId, long amount) {
		this.customerId = customerId;
		this.orderId = orderId;
		this.claimId = claimId;
		this.amount = amount;
	}

	public static PurchaseHistory create(Long customerId, Long orderId, Long claimId, long amount) {
		return PurchaseHistory.builder()
			.customerId(customerId)
			.orderId(orderId)
			.claimId(claimId)
			.amount(amount)
			.build();
	}
}
