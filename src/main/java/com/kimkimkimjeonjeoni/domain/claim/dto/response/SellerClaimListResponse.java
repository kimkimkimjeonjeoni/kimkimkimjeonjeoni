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
public class SellerClaimListResponse {

	private final Long claimId;
	private final String claimNumber;
	private final Long orderId;
	private final ClaimType claimType;
	private final ClaimStatus status;
	private final ClaimReasonType claimReasonType;
	private final List<SellerClaimItemResponse> items;
	private final LocalDateTime createdAt;

	public static SellerClaimListResponse of(Claim claim, List<SellerClaimItemResponse> items) {
		return new SellerClaimListResponse(
			claim.getId(),
			claim.getClaimNumber(),
			claim.getOrderId(),
			claim.getClaimType(),
			claim.getStatus(),
			claim.getClaimReasonType(),
			items,
			claim.getCreatedAt());
	}
}
