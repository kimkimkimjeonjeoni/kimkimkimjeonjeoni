package com.kimkimkimjeonjeoni.domain.category.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryTreeResponse;
import com.kimkimkimjeonjeoni.domain.category.service.CategoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/categories")
public class CategoryController {

	private final CategoryService categoryService;

	@GetMapping
	public ResponseEntity<ApiResponse<List<CategoryTreeResponse>>> findCategoryTree() {
		return ResponseEntity.ok(ApiResponse.ok(categoryService.findCategoryTree()));
	}
}
