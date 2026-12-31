package com.kimkimkimjeonjeoni.domain.timesale.dto.info;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class TimeSaleOrderInfo {

	private final Long timeSaleProductId;
	private final Long productId;
	private final long salePrice;
	private final int remainingQuantity; //조회 시점, 실제 차감은 락 + 다시 확인

	public boolean hasRemaining(int quantity) {
		return quantity <= remainingQuantity;
	}

	public boolean isSoldOut() {
		return remainingQuantity <= 0;
	}

}
