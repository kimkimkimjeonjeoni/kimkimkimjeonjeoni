package com.kimkimkimjeonjeoni.domain.category.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CategoryErrorCode;
import com.kimkimkimjeonjeoni.domain.category.dto.request.CategoryCreateRequest;
import com.kimkimkimjeonjeoni.domain.category.dto.request.CategoryUpdateRequest;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryTreeResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

	private final CategoryRepository categoryRepository;
	private final ProductRepository productRepository;

	// 카테고리 수가 많지 않아 한 번에 조회한 뒤 메모리에서 트리로 조립한다 (N+1 방지)
	public List<CategoryTreeResponse> findCategoryTree() {
		List<Category> categories = categoryRepository.findAllByOrderBySortOrderAscIdAsc();
		Map<Long, List<Category>> childrenByParentId = categories.stream()
			.filter(category -> category.getParentId() != null)
			.collect(Collectors.groupingBy(Category::getParentId));

		return categories.stream()
			.filter(category -> category.getParentId() == null)
			.map(root -> toTree(root, childrenByParentId))
			.toList();
	}

	@Transactional
	public CategoryResponse createCategory(CategoryCreateRequest request) {
		Category parent = null;
		if (request.getParentId() != null) {
			parent = findCategoryById(request.getParentId());
			validateCanHaveChild(parent);
		}
		if (categoryRepository.existsByParentIdAndName(request.getParentId(), request.getName())) {
			throw new BusinessException(CategoryErrorCode.DUPLICATE_CATEGORY_NAME);
		}

		Category category = Category.create(request.getName(), parent, request.getSortOrder());
		return CategoryResponse.from(categoryRepository.save(category));
	}

	@Transactional
	public CategoryResponse updateCategory(Long categoryId, CategoryUpdateRequest request) {
		Category category = findCategoryById(categoryId);
		if (categoryRepository.existsByParentIdAndNameAndIdNot(category.getParentId(), request.getName(),
			categoryId)) {
			throw new BusinessException(CategoryErrorCode.DUPLICATE_CATEGORY_NAME);
		}

		category.update(request.getName(), request.getSortOrder());
		return CategoryResponse.from(category);
	}

	@Transactional
	public void removeCategory(Long categoryId) {
		Category category = findCategoryById(categoryId);
		if (categoryRepository.existsByParentId(categoryId)) {
			throw new BusinessException(CategoryErrorCode.CATEGORY_HAS_CHILDREN);
		}
		if (productRepository.existsByCategoryIdAndDeletedAtIsNull(categoryId)) {
			throw new BusinessException(CategoryErrorCode.CATEGORY_HAS_PRODUCTS);
		}

		categoryRepository.delete(category);
	}

	private Category findCategoryById(Long categoryId) {
		return categoryRepository.findById(categoryId)
			.orElseThrow(() -> new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND));
	}

	private void validateCanHaveChild(Category parent) {
		if (!parent.canHaveChild()) {
			throw new BusinessException(CategoryErrorCode.CATEGORY_DEPTH_EXCEEDED);
		}
	}

	private CategoryTreeResponse toTree(Category category, Map<Long, List<Category>> childrenByParentId) {
		List<CategoryTreeResponse> children = childrenByParentId.getOrDefault(category.getId(), List.of())
			.stream()
			.map(child -> toTree(child, childrenByParentId))
			.toList();
		return CategoryTreeResponse.of(category, children);
	}
}
