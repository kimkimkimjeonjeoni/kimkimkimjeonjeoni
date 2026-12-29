package com.kimkimkimjeonjeoni.domain.category.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.category.dto.request.CategoryCreateRequest;
import com.kimkimkimjeonjeoni.domain.category.dto.request.CategoryUpdateRequest;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.service.CategoryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// /admin/** 는 SecurityConfig 에서 ADMIN 권한만 접근 가능
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/categories")
public class AdminCategoryController {

	private final CategoryService categoryService;

	@PostMapping
	@AdminLog(action = "CATEGORY_CREATE", targetType = "CATEGORY", targetIdField = "id")
	public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
		@Valid
		@RequestBody
		CategoryCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(categoryService.createCategory(request)));
	}

	@PatchMapping("/{categoryId}")
	@AdminLog(action = "CATEGORY_UPDATE", targetType = "CATEGORY", targetIdParam = "categoryId")
	public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
		@PathVariable
		Long categoryId,
		@Valid
		@RequestBody
		CategoryUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(categoryService.updateCategory(categoryId, request)));
	}

	@DeleteMapping("/{categoryId}")
	@AdminLog(action = "CATEGORY_DELETE", targetType = "CATEGORY", targetIdParam = "categoryId")
	public ResponseEntity<ApiResponse<Void>> removeCategory(
		@PathVariable
		Long categoryId) {
		categoryService.removeCategory(categoryId);
		return ResponseEntity.ok(ApiResponse.ok());
	}
}
