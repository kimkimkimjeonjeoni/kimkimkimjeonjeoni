package com.kimkimkimjeonjeoni.domain.order.dto.request;

import java.time.LocalDate;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;

import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;

@Getter
public class SellerOrderItemSearchRequest {

	private static final int DEFAULT_PAGE = 0;
	private static final int DEFAULT_SIZE = 10;
	private static final int DEFAULT_PERIOD_MONTHS = 3;
	private static final String DEFAULT_SORT_ORDER = "DESC";

	@Min(value = 0, message = "페이지는 {value} 이상이어야 합니다.")
	private final Integer page;

	@Min(value = 1, message = "개수는 {value}개 이상이어야 합니다.")
	@Max(value = 50, message = "개수는 {value}개 이하여야 합니다.")
	private final Integer size;

	@Pattern(regexp = "DESC|ASC", message = "정렬은 DESC/ASC만 가능합니다.")
	private final String sortOrder;

	// 주문번호 또는 상품명
	@Size(max = 100, message = "검색어는 {max}자 이하여야 합니다.")
	private final String keyword;

	private final OrderItemStatus status;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private final LocalDate startDate;

	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
	private final LocalDate endDate;

	@AssertTrue(message = "시작일은 종료일보다 늦을 수 없습니다.")
	public boolean isValidPeriod() {
		return startDate == null || endDate == null || !startDate.isAfter(endDate);
	}

	public SellerOrderItemSearchRequest(Integer page, Integer size, String sortOrder, String keyword,
		OrderItemStatus status,
		LocalDate startDate, LocalDate endDate) {
		this.page = (page == null) ? DEFAULT_PAGE : page;
		this.size = (size == null) ? DEFAULT_SIZE : size;
		this.sortOrder = (sortOrder == null || sortOrder.isBlank()) ? DEFAULT_SORT_ORDER : sortOrder.trim();
		this.keyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
		this.status = status;
		LocalDate periodEnd = (endDate == null) ? LocalDate.now() : endDate;
		this.startDate = (startDate == null) ? periodEnd.minusMonths(DEFAULT_PERIOD_MONTHS) : startDate;
		this.endDate = endDate;
	}

	public Pageable toPageable() {
		return PageRequest.of(page, size);
	}

	public boolean isAscending() {
		return "ASC".equals(sortOrder);
	}
}
