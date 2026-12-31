package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerClaimStatusUpdateResponse {

	private final Long claimId;
	private final ClaimStatus status;
	private final String rejectReason;

	public static SellerClaimStatusUpdateResponse from(Claim claim) {
		return new SellerClaimStatusUpdateResponse(claim.getId(), claim.getStatus(), claim.getRejectReason());
	}
}
