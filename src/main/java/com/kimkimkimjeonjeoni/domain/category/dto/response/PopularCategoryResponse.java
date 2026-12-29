package com.kimkimkimjeonjeoni.domain.category.dto.response;

import com.kimkimkimjeonjeoni.domain.category.entity.Category;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PopularCategoryResponse {

	private final int rank;
	private final Long categoryId;
	private final String name;

	public static PopularCategoryResponse of(int rank, Category category) {
		return new PopularCategoryResponse(rank, category.getId(), category.getName());
	}
}
