package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"productAmount", "discountAmount", "shippingFee", "deliveryFeeRefund", "refundAmount"})
public class ClaimEstimateResponse {

	private final long productAmount;
	private final long discountAmount;
	private final long shippingFee;
	private final long deliveryFeeRefund;
	private final long refundAmount;

	public static ClaimEstimateResponse of(long productAmount, long discountAmount, long shippingFee,
		long deliveryFeeRefund, long refundAmount) {
		return new ClaimEstimateResponse(
			productAmount,
			discountAmount,
			shippingFee,
			deliveryFeeRefund,
			refundAmount);
	}
}
