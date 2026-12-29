package com.kimkimkimjeonjeoni.domain.product.controller;

import static org.mockito.ArgumentMatchers.*;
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
import com.kimkimkimjeonjeoni.domain.product.service.SellerProductService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@WebMvcTest(controllers = SellerProductController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class SellerProductControllerTest {

	private static final Long SELLER_ID = 1L;

	// 바디에 sellerId 를 넣어도 무시되고 토큰의 셀러 ID 가 쓰여야 한다
	private static final String CREATE_BODY = """
		{"sellerId": 999, "categoryId": 3, "name": "반소매 티셔츠", "price": 19000, "stock": 10}
		""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private SellerProductService sellerProductService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	@Test
	@DisplayName("상품 등록은 요청 바디가 아니라 토큰의 셀러 ID로 처리한다")
	void createProduct_usesSellerIdFromToken() throws Exception {
		mockMvc.perform(post("/seller/products").with(loginAs(SELLER_ID, UserRole.SELLER))
			.contentType(MediaType.APPLICATION_JSON)
			.content(CREATE_BODY))
			.andExpect(status().isCreated());

		then(sellerProductService).should().createProduct(eq(SELLER_ID), any());
	}

	@Test
	@DisplayName("필수값이 없거나 음수면 400과 필드별 검증 메시지를 반환한다")
	void createProduct_invalidInput_returns400() throws Exception {
		mockMvc.perform(post("/seller/products").with(loginAs(SELLER_ID, UserRole.SELLER))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"name": "", "price": -1, "stock": -1}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"))
			.andExpect(jsonPath("$.validationErrors.length()").value(4));
		then(sellerProductService).should(never()).createProduct(any(), any());
	}

	@Test
	@DisplayName("셀러가 아니면 상품을 등록할 수 없다 (403)")
	void createProduct_byCustomer_returns403() throws Exception {
		mockMvc.perform(post("/seller/products").with(loginAs(5L, UserRole.CUSTOMER))
			.contentType(MediaType.APPLICATION_JSON)
			.content(CREATE_BODY))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("AUTH-002"));
	}

	@Test
	@DisplayName("재고를 수정할 때 화면에서 본 재고(currentStock)를 보내지 않으면 400을 반환한다")
	void updateProductStock_withoutCurrentStock_returns400() throws Exception {
		mockMvc.perform(patch("/seller/products/100/stock").with(loginAs(SELLER_ID, UserRole.SELLER))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"stock": 15}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.validationErrors.length()").value(1));
		then(sellerProductService).should(never()).updateProductStock(any(), any(), any());
	}

	@Test
	@DisplayName("가격은 재고 없이 따로 수정할 수 있고, 음수면 400을 반환한다")
	void updateProductPrice_validatesPrice() throws Exception {
		mockMvc.perform(patch("/seller/products/100/price").with(loginAs(SELLER_ID, UserRole.SELLER))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"price": 25000}
				"""))
			.andExpect(status().isOk());
		then(sellerProductService).should().updateProductPrice(eq(SELLER_ID), eq(100L), any());

		mockMvc.perform(patch("/seller/products/100/price").with(loginAs(SELLER_ID, UserRole.SELLER))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"price": -1}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.validationErrors.length()").value(1));
		then(sellerProductService).shouldHaveNoMoreInteractions();
	}

	@Test
	@DisplayName("다른 셀러의 상품을 삭제하면 404를 반환한다")
	void removeProduct_otherSellersProduct_returns404() throws Exception {
		willThrow(new BusinessException(ProductErrorCode.PRODUCT_NOT_FOUND))
			.given(sellerProductService).removeProduct(SELLER_ID, 100L);

		mockMvc.perform(delete("/seller/products/100").with(loginAs(SELLER_ID, UserRole.SELLER)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.code").value("PRODUCT-001"));
	}

	@Test
	@DisplayName("로그인하지 않으면 내 상품 목록을 조회할 수 없다 (401)")
	void findMyProductList_withoutLogin_returns401() throws Exception {
		mockMvc.perform(get("/seller/products"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.code").value("AUTH-001"));
	}

	// JwtAuthFilter 가 만드는 것과 같은 형태(AuthUser principal + ROLE_ 권한)로 로그인 상태를 만든다
	private RequestPostProcessor loginAs(Long userId, UserRole role) {
		AuthUser authUser = new AuthUser(userId, role, null);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
	}
}
