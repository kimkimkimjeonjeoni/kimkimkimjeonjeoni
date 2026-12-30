package com.kimkimkimjeonjeoni.domain.claim.dto.response;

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
@JsonPropertyOrder({"claimId", "claimNumber", "claimType", "claimReasonType", "claimStatus",
	"refundAmount"})
public class ClaimCreateResponse {

	private final Long claimId;
	private final String claimNumber;
	private final ClaimType claimType;
	private final ClaimReasonType claimReasonType;
	private final ClaimStatus claimStatus;
	private final long refundAmount;

	public static ClaimCreateResponse from(Claim claim) {
		return new ClaimCreateResponse(
			claim.getId(),
			claim.getClaimNumber(),
			claim.getClaimType(),
			claim.getClaimReasonType(),
			claim.getStatus(),
			claim.getRefundAmount());
	}
}
