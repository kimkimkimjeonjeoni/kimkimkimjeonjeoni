package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"claimId", "claimNumber", "orderNumber", "claimType", "status", "claimReasonType", "reason",
	"rejectReason", "pickupAddress", "items", "shippingFee", "refundAmount", "requestedAt"})
public class ClaimDetailResponse {

	private final Long claimId;
	private final String claimNumber;
	private final String orderNumber;
	private final ClaimType claimType;
	private final ClaimStatus status;
	private final ClaimReasonType claimReasonType;
	private final String reason;
	private final String rejectReason;
	private final String pickupAddress;
	private final List<ClaimItemResponse> items;
	private final long shippingFee;
	private final Long refundAmount;
	private final LocalDateTime requestedAt;

	public static ClaimDetailResponse of(Claim claim, String orderNumber, List<ClaimItemResponse> items) {
		return new ClaimDetailResponse(
			claim.getId(),
			claim.getClaimNumber(),
			orderNumber,
			claim.getClaimType(),
			claim.getStatus(),
			claim.getClaimReasonType(),
			claim.getReason(),
			claim.getRejectReason(),
			claim.getPickupAddress(),
			items,
			claim.getShippingFee(),
			claim.isRefundable() ? claim.getRefundAmount() : null,
			claim.getCreatedAt());
	}
}
