package com.kimkimkimjeonjeoni.domain.category.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryTreeResponse;
import com.kimkimkimjeonjeoni.domain.category.dto.response.PopularCategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.service.CategoryService;
import com.kimkimkimjeonjeoni.domain.category.service.PopularCategoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/categories")
public class CategoryController {

	private final CategoryService categoryService;
	private final PopularCategoryService popularCategoryService;

	@GetMapping
	public ResponseEntity<ApiResponse<List<CategoryTreeResponse>>> findCategoryTree() {
		return ResponseEntity.ok(ApiResponse.ok(categoryService.findCategoryTree()));
	}

	// 오늘 상품을 본 사람이 많은 카테고리(소분류)를 순위대로 최대 10개 반환한다
	@GetMapping("/popular")
	public ResponseEntity<ApiResponse<List<PopularCategoryResponse>>> findPopularCategoryList() {
		return ResponseEntity.ok(ApiResponse.ok(popularCategoryService.findPopularCategoryList()));
	}
}
