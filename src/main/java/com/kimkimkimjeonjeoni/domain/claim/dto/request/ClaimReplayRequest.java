package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClaimReplayRequest {

	private Long customerId;
	private String idempotencyKey;
	private ClaimCreateRequest request;

	private ClaimReplayRequest(Long customerId, String idempotencyKey, ClaimCreateRequest request) {
		this.customerId = customerId;
		this.idempotencyKey = idempotencyKey;
		this.request = request;
	}

	public static ClaimReplayRequest of(Long customerId, String idempotencyKey, ClaimCreateRequest request) {
		return new ClaimReplayRequest(customerId, idempotencyKey, request);
	}
}
