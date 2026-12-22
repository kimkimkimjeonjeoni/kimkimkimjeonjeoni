package com.kimkimkimjeonjeoni.domain.category.dto.response;

import com.kimkimkimjeonjeoni.domain.category.entity.Category;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CategoryResponse {

	private final Long id;
	private final String name;
	private final Long parentId;
	private final int depth;
	private final int sortOrder;

	public static CategoryResponse from(Category category) {
		return new CategoryResponse(category.getId(), category.getName(), category.getParentId(),
			category.getDepth(), category.getSortOrder());
	}
}
