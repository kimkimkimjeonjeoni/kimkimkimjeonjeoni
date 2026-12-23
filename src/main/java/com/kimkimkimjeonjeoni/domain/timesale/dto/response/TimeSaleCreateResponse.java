package com.kimkimkimjeonjeoni.domain.timesale.dto.response;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class TimeSaleCreateResponse {

	private final Long timeSaleId;

	public static TimeSaleCreateResponse from(TimeSale timeSale) {
		return new TimeSaleCreateResponse(timeSale.getId());
	}
}
