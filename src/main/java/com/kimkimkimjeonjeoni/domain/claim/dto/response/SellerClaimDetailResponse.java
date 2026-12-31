package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerClaimDetailResponse {

	private final Long claimId;
	private final String claimNumber;
	private final Long orderId;
	private final String orderNumber;
	private final ClaimType claimType;
	private final ClaimStatus status;
	private final ClaimReasonType claimReasonType;
	private final String reason;
	private final String rejectReason;
	private final long refundAmount;
	private final long shippingFee;
	private final String pickupAddress;
	private final List<SellerClaimItemResponse> items;
	private final LocalDateTime createdAt;
	private final LocalDateTime completedAt;

	public static SellerClaimDetailResponse of(Claim claim, String orderNumber, List<SellerClaimItemResponse> items) {
		return new SellerClaimDetailResponse(
			claim.getId(),
			claim.getClaimNumber(),
			claim.getOrderId(),
			orderNumber,
			claim.getClaimType(),
			claim.getStatus(),
			claim.getClaimReasonType(),
			claim.getReason(),
			claim.getRejectReason(),
			claim.getRefundAmount(),
			claim.getShippingFee(),
			claim.getPickupAddress(),
			items,
			claim.getCreatedAt(),
			claim.getCompletedAt());
	}
}
