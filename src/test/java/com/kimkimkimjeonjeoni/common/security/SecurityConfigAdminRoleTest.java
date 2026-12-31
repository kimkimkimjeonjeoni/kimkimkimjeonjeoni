package com.kimkimkimjeonjeoni.common.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.product.controller.AdminProductController;
import com.kimkimkimjeonjeoni.domain.product.service.AdminProductService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

// 여러 PR 이 SecurityConfig 의 같은 줄을 수정하므로, 충돌을 풀다가 권한 규칙이 빠지면 이 테스트가 실패한다
@WebMvcTest(controllers = AdminProductController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class SecurityConfigAdminRoleTest {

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

	@ParameterizedTest
	@ValueSource(strings = {"/admin/products", "/admin/categories", "/admin/coupons", "/admin/coupon-events",
		"/admin/time-sales", "/admin/payment-issues"})
	@DisplayName("CS 관리자는 상품, 카테고리, 쿠폰, 이벤트, 타임세일, 결제 이슈 관리자 API에 접근할 수 없다 (403)")
	void adminApi_byCsAdmin_returns403(String url) throws Exception {
		AuthUser authUser = new AuthUser(1L, UserRole.ADMIN, AdminRole.CS);
		UsernamePasswordAuthenticationToken csAdmin = new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_CS")));

		mockMvc.perform(get(url).with(authentication(csAdmin)))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.code").value("AUTH-002"));
	}
}
