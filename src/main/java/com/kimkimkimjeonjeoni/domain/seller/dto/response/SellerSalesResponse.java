package com.kimkimkimjeonjeoni.domain.seller.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.kimkimkimjeonjeoni.domain.seller.enums.SalesPeriod;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerSalesResponse {

	private final SalesPeriod period;
	private final LocalDate from;
	private final LocalDate to;
	private final long totalSalesAmount;
	private final List<SellerSalesItemResponse> items;

	public static SellerSalesResponse of(SalesPeriod period, LocalDate from, LocalDate to,
		List<SellerSalesItemResponse> items) {
		return new SellerSalesResponse(
			period,
			from,
			to,
			items.stream().mapToLong(SellerSalesItemResponse::getSalesAmount).sum(),
			items);
	}
}
