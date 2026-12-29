package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import java.util.List;

import com.kimkimkimjeonjeoni.domain.seller.repository.dto.SalesOrderItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 기간 라벨 하나(하루, 한 주, 한 달)의 집계
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerSalesItemResponse {

	private final String label;
	private final long orderCount;
	private final long salesAmount;
	private final long refundAmount;

	public static SellerSalesItemResponse of(String label, List<SalesOrderItem> orderItems) {
		return new SellerSalesItemResponse(
			label,
			orderItems.size(),
			orderItems.stream().mapToLong(SalesOrderItem::getSalesAmount).sum(),
			orderItems.stream().mapToLong(SalesOrderItem::getRefundAmount).sum());
	}
}
