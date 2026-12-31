package com.kimkimkimjeonjeoni.domain.claim.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.util.NumberGenUtil;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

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
@Table(name = "claims", indexes = {
	@Index(name = "idx_clm_order_id", columnList = "order_id"),
	@Index(name = "idx_clm_customer_created", columnList = "customer_id, created_at"),
	@Index(name = "idx_clm_brand_created", columnList = "brand_id, created_at")
}, uniqueConstraints = @UniqueConstraint(
	name = "uk_clm_customer_idempotency_key", columnNames = {"customer_id", "idempotency_key"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Claim {

	private static final long RETURN_SHIPPING_FEE = 3_000L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 30)
	private String claimNumber;

	@Column(name = "order_id", nullable = false)
	private Long orderId;

	@Column(name = "customer_id", nullable = false)
	private Long customerId;

	@Column(name = "brand_id", nullable = false)
	private Long brandId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ClaimType claimType;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ClaimStatus status;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ClaimReasonType claimReasonType;

	@Column(length = 500)
	private String reason;

	@Column(length = 500)
	private String rejectReason;

	@Column(nullable = false)
	private long refundAmount; // 고객에게 돌려줄 금액 (반품 배송비 차감 후)

	@Column(nullable = false)
	private long shippingFee;

	private String pickupAddress;

	@Column(name = "idempotency_key", updatable = false, length = 36)
	private String idempotencyKey;

	@Column(name = "request_hash", updatable = false, length = 64)
	private String requestHash;

	private LocalDateTime completedAt;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Claim(String claimNumber, Long orderId, Long customerId, Long brandId, ClaimType claimType,
		ClaimReasonType claimReasonType, String reason, String pickupAddress, long totalRefundAmount,
		String idempotencyKey, String requestHash) {
		this.claimNumber = claimNumber;
		this.orderId = orderId;
		this.customerId = customerId;
		this.brandId = brandId;
		this.claimType = claimType;
		this.status = ClaimStatus.REQUESTED;
		this.claimReasonType = claimReasonType;
		this.reason = reason;
		this.pickupAddress = pickupAddress;
		this.idempotencyKey = idempotencyKey;
		this.requestHash = requestHash;
		validate();
		this.shippingFee = calculateShippingFee(claimType, claimReasonType);
		this.refundAmount = calculateRefundAmount(claimType, totalRefundAmount, shippingFee);
	}

	public static Claim create(Long orderId, Long customerId, Long brandId,
		ClaimType claimType, ClaimReasonType claimReasonType, String reason, String pickupAddress,
		long totalRefundAmount, String idempotencyKey, String requestHash) {
		return Claim.builder()
			.claimNumber(NumberGenUtil.generateClaimNumber())
			.orderId(orderId)
			.customerId(customerId)
			.brandId(brandId)
			.claimType(claimType)
			.claimReasonType(claimReasonType)
			.reason(reason)
			.pickupAddress(pickupAddress)
			.totalRefundAmount(totalRefundAmount)
			.idempotencyKey(idempotencyKey)
			.requestHash(requestHash)
			.build();
	}

	// 같은 내용의 요청으로 만든 클레임인지
	public boolean isCreatedBy(String requestHash) {
		return requestHash.equals(this.requestHash);
	}

	// 클레임 완료 처리
	public void complete(LocalDateTime now) {
		ClaimStatus required = claimType == ClaimType.CANCEL ? ClaimStatus.REQUESTED : ClaimStatus.INSPECTING;
		if (status != required) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM_STATUS);
		}
		this.status = ClaimStatus.COMPLETED;
		this.completedAt = now;
	}

	// 셀러의 반품·교환 처리 단계 변경 (취소는 셀러 승인 없이 완료되므로 바꿀 수 없다)
	public void updateStatusBySeller(ClaimStatus target, String rejectReason) {
		if (claimType == ClaimType.CANCEL || !status.canTransitionTo(target)) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM_STATUS);
		}
		if (target == ClaimStatus.REJECTED) {
			if (rejectReason == null || rejectReason.isBlank()) {
				throw new BusinessException(ClaimErrorCode.REJECT_REASON_REQUIRED);
			}
			this.rejectReason = rejectReason;
		}
		this.status = target;
	}

	// 클레임 철회 (셀러가 처리하기 전에만 가능)
	public void withdraw() {
		if (!status.canTransitionTo(ClaimStatus.WITHDRAWN)) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM_STATUS);
		}
		this.status = ClaimStatus.WITHDRAWN;
	}

	// 교환은 판매자 귀책 사유만 가능
	public static void validateExchangeReason(ClaimType claimType, ClaimReasonType claimReasonType) {
		if (claimType == ClaimType.EXCHANGE && claimReasonType.isBuyerFault()) {
			throw new BusinessException(ClaimErrorCode.EXCHANGE_REASON_NOT_ALLOWED);
		}
	}

	// 반품 배송비
	public static long calculateShippingFee(ClaimType claimType, ClaimReasonType claimReasonType) {
		if (claimType == ClaimType.CANCEL || !claimReasonType.isBuyerFault()) {
			return 0; // 취소 + 판매자 귀책은 배송비 무료
		}
		return RETURN_SHIPPING_FEE;
	}

	// 환불 금액 = 상품 환불액 (+ 전체 취소면 배송비) - 반품 배송비
	public static long calculateRefundAmount(ClaimType claimType, long totalRefundAmount, long shippingFee) {
		if (claimType == ClaimType.EXCHANGE) {
			return 0;
		}
		return Math.max(totalRefundAmount - shippingFee, 0);
	}

	public boolean isRefundable() {
		return status != ClaimStatus.REJECTED && status != ClaimStatus.WITHDRAWN;
	}

	// ================================== Helper =========================================

	private void validate() {
		if (claimNumber == null || orderId == null || customerId == null || brandId == null
			|| claimType == null || claimReasonType == null || idempotencyKey == null || requestHash == null) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM);
		}
		if (claimType.isPickupRequired() && (pickupAddress == null || pickupAddress.isBlank())) {
			throw new BusinessException(ClaimErrorCode.PICKUP_ADDRESS_REQUIRED);
		}

		validateExchangeReason(claimType, claimReasonType);

		if (claimReasonType.isReasonRequired() && (reason == null || reason.isBlank())) {
			throw new BusinessException(ClaimErrorCode.CLAIM_REASON_REQUIRED);
		}
	}
}
