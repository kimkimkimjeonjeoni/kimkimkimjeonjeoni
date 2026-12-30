package com.kimkimkimjeonjeoni.domain.claim.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;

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
@Table(name = "claim_items", uniqueConstraints = @UniqueConstraint(name = "uk_ci_claim_order_item", columnNames = {
	"claim_id", "order_item_id"}), indexes = @Index(name = "idx_ci_order_item_id", columnList = "order_item_id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClaimItem {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "claim_id", nullable = false)
	private Long claimId;

	@Column(name = "order_item_id", nullable = false)
	private Long orderItemId;

	@Column(nullable = false)
	private int quantity;

	@Column(nullable = false)
	private long refundAmount; // 반품 배송비 차감 전 금액 (OrderItem.refund에 사용)

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Builder(access = AccessLevel.PRIVATE)
	private ClaimItem(Long claimId, Long orderItemId, int quantity, long refundAmount) {
		this.claimId = claimId;
		this.orderItemId = orderItemId;
		this.quantity = quantity;
		this.refundAmount = refundAmount;
		validate();
	}

	public static ClaimItem create(Long claimId, Long orderItemId, int quantity, long refundAmount) {
		return ClaimItem.builder()
			.claimId(claimId)
			.orderItemId(orderItemId)
			.quantity(quantity)
			.refundAmount(refundAmount)
			.build();
	}

	// ========================== Helper ============================

	private void validate() {
		if (claimId == null || orderItemId == null || refundAmount < 0) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM);
		}
		if (quantity <= 0) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM_QUANTITY);
		}
	}
}
