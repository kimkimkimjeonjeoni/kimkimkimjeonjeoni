package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"claimId", "status"})
public class ClaimWithdrawResponse {

	private final Long claimId;
	private final ClaimStatus status;

	public static ClaimWithdrawResponse from(Claim claim) {
		return new ClaimWithdrawResponse(claim.getId(), claim.getStatus());
	}
}
