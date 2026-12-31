package com.kimkimkimjeonjeoni.domain.product.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.category.service.PopularCategoryService;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductDetailResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@WebMvcTest(controllers = CustomerProductController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class CustomerProductControllerTest {

	private static final Long CUSTOMER_ID = 1L;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CustomerProductService customerProductService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	@MockitoBean
	private PopularCategoryService popularCategoryService;

	@Test
	@DisplayName("정렬을 지정하지 않으면 최신순(id 내림차순)으로 조회한다")
	void findProductList_defaultSort_isLatest() throws Exception {
		mockMvc.perform(get("/customer/products").param("categoryId", "1")
			.with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isOk());

		ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
		then(customerProductService).should().findProductList(eq(1L), captor.capture());
		Sort.Order order = captor.getValue().getSort().getOrderFor("id");
		assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
	}

	@Test
	@DisplayName("지원하지 않는 정렬 기준이면 500이 아니라 400을 반환한다")
	void findProductList_unsupportedSort_returns400() throws Exception {
		given(customerProductService.findProductList(any(), any()))
			.willThrow(new BusinessException(ProductErrorCode.PRODUCT_INVALID_SORT));

		mockMvc.perform(get("/customer/products").param("sort", "foo")
			.with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("PRODUCT-005"));
	}

	@Test
	@DisplayName("승인되지 않은 상품 상세를 조회하면 404를 반환한다")
	void findProduct_notApproved_returns404() throws Exception {
		given(customerProductService.findProduct(100L))
			.willThrow(new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND));

		mockMvc.perform(get("/customer/products/100").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("PRODUCT-001"));
		then(popularCategoryService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("상품 목록과 상세는 비로그인 사용자도 조회할 수 있다")
	void findProductListAndDetail_withoutLogin_returns200() throws Exception {
		given(customerProductService.findProduct(100L)).willReturn(createProductResponse());
		mockMvc.perform(get("/customer/products"))
			.andExpect(status().isOk());
		mockMvc.perform(get("/customer/products/100"))
			.andExpect(status().isOk());
	}

	@Test
	@DisplayName("상품 상세를 보면 그 상품의 카테고리를 세고, 비로그인은 IP 로, 로그인은 역할과 id 로 구분한다")
	void findProduct_recordsCategoryView() throws Exception {
		given(customerProductService.findProduct(100L)).willReturn(createProductResponse());

		mockMvc.perform(get("/customer/products/100")).andExpect(status().isOk());
		mockMvc.perform(get("/customer/products/100").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isOk());

		then(popularCategoryService).should().createViewRecord(2L, "GUEST:127.0.0.1");
		then(popularCategoryService).should().createViewRecord(2L, "CUSTOMER:1");
	}

	// 카테고리 id 가 2인 상품
	private CustomerProductDetailResponse createProductResponse() {
		return CustomerProductDetailResponse.from(
			Product.create(1L, 10L, 2L, "반소매 티셔츠", 10_000L, "설명", 5, "thumb.png"), null);
	}

	// JwtAuthFilter 가 만드는 것과 같은 형태(AuthUser principal + ROLE_ 권한)로 로그인 상태를 만든다
	private RequestPostProcessor loginAs(Long userId, UserRole role) {
		AuthUser authUser = new AuthUser(userId, role, null);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
	}
}
