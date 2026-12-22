package com.kimkimkimjeonjeoni.domain.category.dto.response;

import java.util.List;

import com.kimkimkimjeonjeoni.domain.category.entity.Category;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class CategoryTreeResponse {

	private final Long id;
	private final String name;
	private final int depth;
	private final List<CategoryTreeResponse> children;

	public static CategoryTreeResponse of(Category category, List<CategoryTreeResponse> children) {
		return new CategoryTreeResponse(category.getId(), category.getName(), category.getDepth(), children);
	}
}
