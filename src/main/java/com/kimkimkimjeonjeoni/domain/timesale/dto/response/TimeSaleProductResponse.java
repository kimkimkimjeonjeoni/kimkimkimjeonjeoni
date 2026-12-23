package com.kimkimkimjeonjeoni.domain.timesale.dto.response;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class TimeSaleProductResponse {

	private final Long timeSaleProductId;
	private final Long productId;
	private final int salePrice;
	private final int limitQuantity;
	private final int remainingQuantity;

	public static TimeSaleProductResponse from(TimeSaleProduct timeSaleProduct) {
		return new TimeSaleProductResponse(timeSaleProduct.getId(), timeSaleProduct.getProductId(),
			timeSaleProduct.getSalePrice(), timeSaleProduct.getLimitQuantity(),
			timeSaleProduct.getLimitQuantity() - timeSaleProduct.getSoldQuantity());
	}
}
