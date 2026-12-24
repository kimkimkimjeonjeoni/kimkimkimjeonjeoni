package com.kimkimkimjeonjeoni.domain.product.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductSearchCacheService;

@WebMvcTest(controllers = ProductSearchController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class ProductSearchControllerTest {

	private static final String SEARCH_URL = "/customer/v1/products/search";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CustomerProductService customerProductService;

	@MockitoBean
	private ProductSearchCacheService productSearchCacheService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@Test
	@DisplayName("비로그인 사용자도 검색할 수 있고 쿼리 파라미터가 검색 조건으로 전달된다")
	void findProductSearchList_withoutLogin_bindsParameters() throws Exception {
		mockMvc.perform(get(SEARCH_URL).param("keyword", "티셔츠").param("brandId", "10")
			.param("minPrice", "1000"))
			.andExpect(status().isOk());

		ArgumentCaptor<ProductSearchRequest> request = ArgumentCaptor.forClass(ProductSearchRequest.class);
		ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
		then(customerProductService).should().findProductSearchList(request.capture(), pageable.capture());
		assertThat(request.getValue().getKeyword()).isEqualTo("티셔츠");
		assertThat(request.getValue().getBrandId()).isEqualTo(10L);
		assertThat(request.getValue().getMinPrice()).isEqualTo(1000L);
		assertThat(request.getValue().getMaxPrice()).isNull();
		assertThat(pageable.getValue().getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "id"));
	}

	@Test
	@DisplayName("v2 도 비로그인으로 검색할 수 있고 캐시를 쓰는 서비스로 전달된다")
	void findCachedProductSearchList_withoutLogin_usesCacheService() throws Exception {
		mockMvc.perform(get("/customer/v2/products/search").param("keyword", "티셔츠"))
			.andExpect(status().isOk());

		then(productSearchCacheService).should().findCachedProductSearchList(any(), any());
		then(customerProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("v2 도 검색어가 없으면 400을 반환한다")
	void findCachedProductSearchList_blankKeyword_returns400() throws Exception {
		mockMvc.perform(get("/customer/v2/products/search").param("keyword", " "))
			.andExpect(status().isBadRequest());
	}

	@Test
	@DisplayName("검색어가 없거나 공백이면 400을 반환한다")
	void findProductSearchList_blankKeyword_returns400() throws Exception {
		mockMvc.perform(get(SEARCH_URL)).andExpect(status().isBadRequest());
		mockMvc.perform(get(SEARCH_URL).param("keyword", "  ")).andExpect(status().isBadRequest());
		then(customerProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("가격이 음수이거나 숫자가 아니면 500이 아니라 400을 반환한다")
	void findProductSearchList_invalidPrice_returns400() throws Exception {
		mockMvc.perform(get(SEARCH_URL).param("keyword", "티셔츠").param("minPrice", "-1"))
			.andExpect(status().isBadRequest());
		mockMvc.perform(get(SEARCH_URL).param("keyword", "티셔츠").param("maxPrice", "abc"))
			.andExpect(status().isBadRequest());
		then(customerProductService).should(never()).findProductSearchList(any(), any());
	}
}
