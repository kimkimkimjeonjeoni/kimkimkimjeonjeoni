package com.kimkimkimjeonjeoni.domain.timesale.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class TimeSaleCurrentResponse {

	private final Long timeSaleId;
	private final String name;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final List<TimeSaleProductResponse> products;

	public static TimeSaleCurrentResponse of(TimeSale timeSale, List<TimeSaleProductResponse> products) {
		return new TimeSaleCurrentResponse(timeSale.getId(), timeSale.getName(), timeSale.getStartAt(),
			timeSale.getEndAt(), products);
	}
}
