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
})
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

	private LocalDateTime completedAt;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Claim(String claimNumber, Long orderId, Long customerId, Long brandId, ClaimType claimType,
		ClaimReasonType claimReasonType, String reason, String pickupAddress, long totalRefundAmount) {
		this.claimNumber = claimNumber;
		this.orderId = orderId;
		this.customerId = customerId;
		this.brandId = brandId;
		this.claimType = claimType;
		this.status = ClaimStatus.REQUESTED;
		this.claimReasonType = claimReasonType;
		this.reason = reason;
		this.pickupAddress = pickupAddress;
		validate();
		this.shippingFee = calculateShippingFee();
		this.refundAmount = claimType == ClaimType.EXCHANGE ? 0 : Math.max(totalRefundAmount - shippingFee, 0);
	}

	public static Claim create(Long orderId, Long customerId, Long brandId,
		ClaimType claimType, ClaimReasonType claimReasonType, String reason, String pickupAddress,
		long totalRefundAmount) {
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
			.build();
	}

	// 클레임 완료 처리 (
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

	// ================================== Helper =========================================

	private long calculateShippingFee() {
		if (claimType == ClaimType.CANCEL || !claimReasonType.isBuyerFault()) {
			return 0; // 취소 + 판매자 귀책은 배송비 무료
		}
		return RETURN_SHIPPING_FEE;
	}

	private void validate() {
		if (claimNumber == null || orderId == null || customerId == null || brandId == null
			|| claimType == null || claimReasonType == null) {
			throw new BusinessException(ClaimErrorCode.INVALID_CLAIM);
		}
		if (claimType.isPickupRequired() && (pickupAddress == null || pickupAddress.isBlank())) {
			throw new BusinessException(ClaimErrorCode.PICKUP_ADDRESS_REQUIRED);
		}

		if (claimReasonType.isReasonRequired() && (reason == null || reason.isBlank())) {
			throw new BusinessException(ClaimErrorCode.CLAIM_REASON_REQUIRED);
		}
	}
}
