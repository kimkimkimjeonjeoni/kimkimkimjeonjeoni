package com.kimkimkimjeonjeoni.domain.category.controller;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CategoryErrorCode;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.category.dto.response.CategoryTreeResponse;
import com.kimkimkimjeonjeoni.domain.category.dto.response.PopularCategoryResponse;
import com.kimkimkimjeonjeoni.domain.category.entity.Category;
import com.kimkimkimjeonjeoni.domain.category.service.CategoryService;
import com.kimkimkimjeonjeoni.domain.category.service.PopularCategoryService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

// 실제 SecurityConfig 와 GlobalExceptionHandler 를 함께 띄워 상태 코드와 공통 응답 형식을 확인한다
@WebMvcTest(controllers = {CategoryController.class, AdminCategoryController.class})
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class CategoryControllerTest {

	private static final String VALID_CREATE_BODY = """
		{"name": "상의", "parentId": null, "sortOrder": 0}
		""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CategoryService categoryService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	@MockitoBean
	private PopularCategoryService popularCategoryService;

	@Test
	@DisplayName("카테고리 트리를 공통 응답 형식으로 반환한다")
	void findCategoryTree_returnsTree() throws Exception {
		Category top = Category.create("상의", null, 0);
		given(categoryService.findCategoryTree()).willReturn(List.of(CategoryTreeResponse.of(top, List.of())));

		mockMvc.perform(get("/customer/categories").with(user("customer").roles("CUSTOMER")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.code").value("SUCCESS"))
			.andExpect(jsonPath("$.data[0].name").value("상의"))
			.andExpect(jsonPath("$.data[0].depth").value(1));
	}

	@Test
	@DisplayName("카테고리 트리는 비로그인 사용자도 조회할 수 있다")
	void findCategoryTree_withoutLogin_returns200() throws Exception {
		given(categoryService.findCategoryTree()).willReturn(List.of());

		mockMvc.perform(get("/customer/categories"))
			.andExpect(status().isOk());
	}

	@Test
	@DisplayName("셀러와 관리자도 카테고리 트리를 조회할 수 있다 (상품 등록·카테고리 관리용)")
	void findCategoryTree_bySellerAndAdmin_returns200() throws Exception {
		given(categoryService.findCategoryTree()).willReturn(List.of());

		mockMvc.perform(get("/customer/categories").with(user("seller").roles("SELLER")))
			.andExpect(status().isOk());
		mockMvc.perform(get("/customer/categories").with(user("admin").roles("ADMIN")))
			.andExpect(status().isOk());
	}

	@Test
	@DisplayName("관리자는 카테고리를 생성하고 201을 받는다")
	void createCategory_byAdmin_returns201() throws Exception {
		given(categoryService.createCategory(any())).willReturn(null);

		mockMvc.perform(post("/admin/categories").with(user("admin").roles("ADMIN", "SUPER"))
			.contentType(MediaType.APPLICATION_JSON)
			.content(VALID_CREATE_BODY))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.status").value(201));
	}

	@Test
	@DisplayName("입력값이 잘못되면 400과 필드별 검증 메시지를 반환한다")
	void createCategory_invalidInput_returns400WithValidationErrors() throws Exception {
		mockMvc.perform(post("/admin/categories").with(user("admin").roles("ADMIN", "SUPER"))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"name": " ", "sortOrder": -1}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"))
			.andExpect(jsonPath("$.validationErrors[*].field", containsInAnyOrder("name", "sortOrder")));
		then(categoryService).should(never()).createCategory(any());
	}

	@Test
	@DisplayName("관리자가 아니면 카테고리를 생성할 수 없다 (403)")
	void createCategory_byCustomer_returns403() throws Exception {
		mockMvc.perform(post("/admin/categories").with(user("customer").roles("CUSTOMER"))
			.contentType(MediaType.APPLICATION_JSON)
			.content(VALID_CREATE_BODY))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("AUTH-002"));
		then(categoryService).should(never()).createCategory(any());
	}

	@Test
	@DisplayName("로그인하지 않으면 카테고리를 생성할 수 없다 (401)")
	void createCategory_withoutLogin_returns401() throws Exception {
		mockMvc.perform(post("/admin/categories")
			.contentType(MediaType.APPLICATION_JSON)
			.content(VALID_CREATE_BODY))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("AUTH-001"));
	}

	@Test
	@DisplayName("없는 카테고리를 삭제하면 404를 반환한다")
	void removeCategory_notFound_returns404() throws Exception {
		willThrow(new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND))
			.given(categoryService).removeCategory(99L);

		mockMvc.perform(delete("/admin/categories/99").with(user("admin").roles("ADMIN", "SUPER")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("CATEGORY-001"));
	}

	@Test
	@DisplayName("하위 카테고리가 있는 카테고리를 삭제하면 409를 반환한다")
	void removeCategory_withChildren_returns409() throws Exception {
		willThrow(new BusinessException(CategoryErrorCode.CATEGORY_HAS_CHILDREN))
			.given(categoryService).removeCategory(1L);

		mockMvc.perform(delete("/admin/categories/1").with(user("admin").roles("ADMIN", "SUPER")))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("CATEGORY-004"));
	}

	@Test
	@DisplayName("카테고리 ID 자리에 숫자가 아닌 값이 오면 500이 아니라 400을 반환한다")
	void removeCategory_invalidPathVariable_returns400() throws Exception {
		mockMvc.perform(delete("/admin/categories/abc").with(user("admin").roles("ADMIN", "SUPER")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"));
	}

	@Test
	@DisplayName("없는 경로로 요청하면 500이 아니라 404를 반환한다")
	void unknownPath_returns404() throws Exception {
		mockMvc.perform(get("/admin/categories/1/unknown").with(user("admin").roles("ADMIN", "SUPER")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("COMMON-002"));
	}

	@Test
	@DisplayName("비로그인 사용자도 인기 카테고리를 순위대로 조회할 수 있다")
	void findPopularCategoryList_withoutLogin_returnsRanking() throws Exception {
		given(popularCategoryService.findPopularCategoryList()).willReturn(
			List.of(PopularCategoryResponse.of(1, Category.create("반소매 티셔츠", null, 0)),
				PopularCategoryResponse.of(2, Category.create("데님 팬츠", null, 0))));

		mockMvc.perform(get("/customer/categories/popular"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].rank").value(1))
			.andExpect(jsonPath("$.data[0].name").value("반소매 티셔츠"))
			.andExpect(jsonPath("$.data[1].name").value("데님 팬츠"));
	}
}
