package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"claimId", "claimNumber", "claimType", "status", "productName", "itemCount", "refundAmount",
	"requestedAt"})
public class ClaimListResponse {

	private final Long claimId;
	private final String claimNumber;
	private final ClaimType claimType;
	private final ClaimStatus status;
	private final String productName;
	private final int itemCount;
	private final Long refundAmount;
	private final LocalDateTime requestedAt;

	public static ClaimListResponse of(Claim claim, List<ClaimItemResponse> items) {
		return new ClaimListResponse(
			claim.getId(),
			claim.getClaimNumber(),
			claim.getClaimType(),
			claim.getStatus(),
			items.get(0).getProductName(),
			items.size(),
			claim.isRefundable() ? claim.getRefundAmount() : null,
			claim.getCreatedAt());
	}
}
