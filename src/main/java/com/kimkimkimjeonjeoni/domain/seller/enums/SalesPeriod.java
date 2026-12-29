package com.kimkimkimjeonjeoni.domain.seller.enums;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

// 매출 집계 단위: 결제일을 어느 칸(라벨)에 넣을지 정한다
public enum SalesPeriod {
	DAILY,
	WEEKLY,
	MONTHLY;

	// DAILY는 날짜, WEEKLY는 그 주 월요일 날짜, MONTHLY는 연-월 (예: 2026-12-29 → 2026-12-29 / 2026-12-28 / 2026-12)
	public String toLabel(LocalDate date) {
		return switch (this) {
			case DAILY -> date.toString();
			case WEEKLY -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString();
			case MONTHLY -> YearMonth.from(date).toString();
		};
	}
}
