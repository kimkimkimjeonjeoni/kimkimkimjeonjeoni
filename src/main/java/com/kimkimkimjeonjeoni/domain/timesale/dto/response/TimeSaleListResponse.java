package com.kimkimkimjeonjeoni.domain.timesale.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class TimeSaleListResponse {

	private final Long timeSaleId;
	private final String name;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;

	public static TimeSaleListResponse from(TimeSale timeSale) {
		return new TimeSaleListResponse(timeSale.getId(), timeSale.getName(), timeSale.getStartAt(),
			timeSale.getEndAt());
	}
}
