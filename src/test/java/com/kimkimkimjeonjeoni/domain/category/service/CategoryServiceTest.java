package com.kimkimkimjeonjeoni.domain.category.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CategoryErrorCode;
import com.kimkimkimjeonjeoni.domain.category.dto.request.CategoryCreateRequest;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryTreeResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.repository.CategoryRepository;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

	@Mock
	private CategoryRepository categoryRepository;

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private CategoryService categoryService;

	@Test
	@DisplayName("카테고리 트리를 대/중/소 계층으로 조립한다")
	void findCategoryTree_buildsThreeLevelTree() {
		Category top = category(1L, "상의", null, 0);
		Category middle = category(2L, "티셔츠", top, 0);
		Category leaf = category(3L, "반소매 티셔츠", middle, 0);
		Category otherTop = category(4L, "하의", null, 1);
		given(categoryRepository.findAllByOrderBySortOrderAscIdAsc()).willReturn(
			List.of(top, middle, leaf, otherTop));

		List<CategoryTreeResponse> tree = categoryService.findCategoryTree();

		assertThat(tree).extracting(CategoryTreeResponse::getName).containsExactly("상의", "하의");
		CategoryTreeResponse middleNode = tree.get(0).getChildren().get(0);
		assertThat(middleNode.getName()).isEqualTo("티셔츠");
		assertThat(middleNode.getChildren()).extracting(CategoryTreeResponse::getDepth).containsExactly(3);
		assertThat(tree.get(1).getChildren()).isEmpty();
	}

	@Test
	@DisplayName("상위 카테고리 아래에 한 단계 깊은 카테고리를 만든다")
	void createCategory_underParent_increasesDepth() {
		Category top = category(1L, "상의", null, 0);
		given(categoryRepository.findById(1L)).willReturn(Optional.of(top));
		given(categoryRepository.existsByParentIdAndName(1L, "티셔츠")).willReturn(false);
		given(categoryRepository.save(any(Category.class))).willAnswer(invocation -> invocation.getArgument(0));

		CategoryResponse response = categoryService.createCategory(createRequest("티셔츠", 1L));

		assertThat(response.getParentId()).isEqualTo(1L);
		assertThat(response.getDepth()).isEqualTo(2);
	}

	@Test
	@DisplayName("소분류 아래에는 카테고리를 만들 수 없다")
	void createCategory_underLeaf_throwsDepthExceeded() {
		Category leaf = category(3L, "반소매 티셔츠", category(2L, "티셔츠", category(1L, "상의", null, 0), 0), 0);
		given(categoryRepository.findById(3L)).willReturn(Optional.of(leaf));

		assertThatThrownBy(() -> categoryService.createCategory(createRequest("오버핏", 3L)))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode").isEqualTo(CategoryErrorCode.CATEGORY_DEPTH_EXCEEDED);
		then(categoryRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("같은 상위 카테고리 아래에 같은 이름은 만들 수 없다")
	void createCategory_duplicateName_throwsConflict() {
		given(categoryRepository.existsByParentIdAndName(null, "상의")).willReturn(true);

		assertThatThrownBy(() -> categoryService.createCategory(createRequest("상의", null)))
			.extracting("errorCode").isEqualTo(CategoryErrorCode.DUPLICATE_CATEGORY_NAME);
	}

	@Test
	@DisplayName("하위 카테고리가 있으면 삭제할 수 없다")
	void removeCategory_withChildren_throwsConflict() {
		given(categoryRepository.findById(1L)).willReturn(Optional.of(category(1L, "상의", null, 0)));
		given(categoryRepository.existsByParentId(1L)).willReturn(true);

		assertThatThrownBy(() -> categoryService.removeCategory(1L))
			.extracting("errorCode").isEqualTo(CategoryErrorCode.CATEGORY_HAS_CHILDREN);
		then(categoryRepository).should(never()).delete(any());
	}

	@Test
	@DisplayName("상품이 있으면 삭제할 수 없다")
	void removeCategory_withProducts_throwsConflict() {
		given(categoryRepository.findById(3L)).willReturn(Optional.of(category(3L, "반소매", null, 0)));
		given(categoryRepository.existsByParentId(3L)).willReturn(false);
		given(productRepository.existsByCategoryIdAndDeletedAtIsNull(3L)).willReturn(true);

		assertThatThrownBy(() -> categoryService.removeCategory(3L))
			.extracting("errorCode").isEqualTo(CategoryErrorCode.CATEGORY_HAS_PRODUCTS);
		then(categoryRepository).should(never()).delete(any());
	}

	@Test
	@DisplayName("없는 카테고리는 404 에러를 던진다")
	void removeCategory_notFound_throwsNotFound() {
		given(categoryRepository.findById(99L)).willReturn(Optional.empty());

		assertThatThrownBy(() -> categoryService.removeCategory(99L))
			.extracting("errorCode").isEqualTo(CategoryErrorCode.CATEGORY_NOT_FOUND);
	}

	private Category category(Long id, String name, Category parent, int sortOrder) {
		Category category = Category.create(name, parent, sortOrder);
		ReflectionTestUtils.setField(category, "id", id);
		return category;
	}

	private CategoryCreateRequest createRequest(String name, Long parentId) {
		CategoryCreateRequest request = new CategoryCreateRequest();
		ReflectionTestUtils.setField(request, "name", name);
		ReflectionTestUtils.setField(request, "parentId", parentId);
		ReflectionTestUtils.setField(request, "sortOrder", 0);
		return request;
	}
}
