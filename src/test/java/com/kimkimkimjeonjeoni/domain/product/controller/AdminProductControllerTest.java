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

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.service.AdminProductService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@WebMvcTest(controllers = AdminProductController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class AdminProductControllerTest {

	private static final Long ADMIN_ID = 1L;

	private static final String APPROVE_BODY = """
		{"contentVersion": 0}
		""";

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdminProductService adminProductService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	@Test
	@DisplayName("관리자는 상품을 승인할 수 있다")
	void approveProduct_byAdmin_returns200() throws Exception {
		mockMvc.perform(patch("/admin/products/100/approve").with(loginAsAdmin(AdminRole.OPERATOR))
			.contentType(MediaType.APPLICATION_JSON)
			.content(APPROVE_BODY))
			.andExpect(status().isOk());

		then(adminProductService).should().approveProduct(eq(ADMIN_ID), eq(100L), any());
	}

	@Test
	@DisplayName("셀러는 자기 상품이라도 승인할 수 없다 (403)")
	void approveProduct_bySeller_returns403() throws Exception {
		mockMvc.perform(patch("/admin/products/100/approve").with(loginAs(2L, UserRole.SELLER)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("AUTH-002"));

		then(adminProductService).should(never()).approveProduct(any(), any(), any());
	}

	@Test
	@DisplayName("CS 관리자는 상품을 승인할 수 없다 (403)")
	void approveProduct_byCsAdmin_returns403() throws Exception {
		mockMvc.perform(patch("/admin/products/100/approve").with(loginAsAdmin(AdminRole.CS)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("AUTH-002"));

		then(adminProductService).should(never()).approveProduct(any(), any(), any());
	}

	@Test
	@DisplayName("이미 심사가 끝난 상품을 승인하면 409를 반환한다")
	void approveProduct_notPending_returns409() throws Exception {
		given(adminProductService.approveProduct(eq(ADMIN_ID), eq(100L), any()))
			.willThrow(new BusinessException(ProductErrorCode.PRODUCT_NOT_PENDING));

		mockMvc.perform(patch("/admin/products/100/approve").with(loginAsAdmin(AdminRole.OPERATOR))
			.contentType(MediaType.APPLICATION_JSON)
			.content(APPROVE_BODY))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("PRODUCT-004"));
	}

	@Test
	@DisplayName("심사 화면에서 본 버전(contentVersion)을 보내지 않으면 승인도 반려도 400을 반환한다")
	void reviewProduct_withoutContentVersion_returns400() throws Exception {
		mockMvc.perform(patch("/admin/products/100/approve").with(loginAsAdmin(AdminRole.OPERATOR))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"));
		mockMvc.perform(patch("/admin/products/100/reject").with(loginAsAdmin(AdminRole.OPERATOR))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"reason": "이미지 불량"}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"));

		then(adminProductService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("반려 사유 없이 반려하면 400과 검증 메시지를 반환한다")
	void rejectProduct_blankReason_returns400() throws Exception {
		mockMvc.perform(patch("/admin/products/100/reject").with(loginAsAdmin(AdminRole.OPERATOR))
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"reason": " ", "contentVersion": 0}
				"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"))
			.andExpect(jsonPath("$.validationErrors.length()").value(1));

		then(adminProductService).should(never()).rejectProduct(any(), any(), any());
	}

	@Test
	@DisplayName("상태를 지정하지 않으면 승인 대기 상품 목록을 조회한다")
	void findProductList_withoutStatus_defaultsToPending() throws Exception {
		mockMvc.perform(get("/admin/products").with(loginAsAdmin(AdminRole.OPERATOR)))
			.andExpect(status().isOk());

		then(adminProductService).should().findProductList(eq(ProductStatus.PENDING), any());
	}

	@Test
	@DisplayName("존재하지 않는 승인 상태로 목록을 조회하면 400을 반환한다")
	void findProductList_invalidStatus_returns400() throws Exception {
		mockMvc.perform(get("/admin/products").param("status", "FOO").with(loginAsAdmin(AdminRole.OPERATOR)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"));
	}

	// 관리자는 ROLE_ADMIN 과 세부 역할(ROLE_SUPER, ROLE_OPERATOR, ROLE_CS)을 함께 가진다
	private RequestPostProcessor loginAsAdmin(AdminRole adminRole) {
		AuthUser authUser = new AuthUser(ADMIN_ID, UserRole.ADMIN, adminRole);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_" + adminRole.name()))));
	}

	// JwtAuthFilter 가 만드는 것과 같은 형태(AuthUser principal + ROLE_ 권한)로 로그인 상태를 만든다
	private RequestPostProcessor loginAs(Long userId, UserRole role) {
		AuthUser authUser = new AuthUser(userId, role, null);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
	}
}
