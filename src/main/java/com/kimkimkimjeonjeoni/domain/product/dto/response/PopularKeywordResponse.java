package com.kimkimkimjeonjeoni.domain.product.dto.response;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PopularKeywordResponse {

	private final int rank;
	private final String keyword;

	public static PopularKeywordResponse of(int rank, String keyword) {
		return new PopularKeywordResponse(rank, keyword);
	}
}
