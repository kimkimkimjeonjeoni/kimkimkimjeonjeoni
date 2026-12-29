package com.kimkimkimjeonjeoni.domain.order.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;
import lombok.Getter;

@Getter
public class SellerOrderItemSummaryRequest {

	private static final int DEFAULT_PERIOD_MONTHS = 3;   // 목록과 같은 기본 기간

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private final LocalDate startDate;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private final LocalDate endDate;

	@AssertTrue(message = "시작일은 종료일보다 늦을 수 없습니다.")
	public boolean isValidPeriod() {
		return !startDate.isAfter(endDate);
	}

	public SellerOrderItemSummaryRequest(LocalDate startDate, LocalDate endDate) {
		this.endDate = (endDate == null) ? LocalDate.now() : endDate;
		this.startDate = (startDate == null) ? this.endDate.minusMonths(DEFAULT_PERIOD_MONTHS) : startDate;
	}
}
