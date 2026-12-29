package com.kimkimkimjeonjeoni.infra.portone.dto;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PortOneCancelRequest {

	private final String storeId;
	private final long amount;
	private final long currentCancellableAmount;
	private final String reason;

	public static PortOneCancelRequest of(String storeId, long amount, long currentCancellableAmount,
		String reason) {
		return new PortOneCancelRequest(storeId, amount, currentCancellableAmount, reason);
	}
}
