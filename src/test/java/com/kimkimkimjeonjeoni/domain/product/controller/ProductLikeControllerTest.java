package com.kimkimkimjeonjeoni.domain.product.controller;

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
import com.kimkimkimjeonjeoni.domain.product.dto.response.ProductLikeResponse;
import com.kimkimkimjeonjeoni.domain.product.service.ProductLikeService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@WebMvcTest(controllers = ProductLikeController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class ProductLikeControllerTest {

	private static final Long CUSTOMER_ID = 5L;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ProductLikeService productLikeService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	@Test
	@DisplayName("고객이 좋아요하면 201과 현재 좋아요 수를 반환한다")
	void likeProduct_returns201() throws Exception {
		given(productLikeService.likeProduct(CUSTOMER_ID, 100L)).willReturn(ProductLikeResponse.of(100L, true, 3));

		mockMvc.perform(post("/customer/products/100/likes").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.data.liked").value(true))
			.andExpect(jsonPath("$.data.likeCount").value(3));
	}

	@Test
	@DisplayName("이미 좋아요한 상품에 다시 좋아요하면 409를 반환한다")
	void likeProduct_duplicate_returns409() throws Exception {
		given(productLikeService.likeProduct(CUSTOMER_ID, 100L))
			.willThrow(new BusinessException(ProductErrorCode.PRODUCT_LIKE_ALREADY_EXISTS));

		mockMvc.perform(post("/customer/products/100/likes").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.code").value("PRODUCT-006"));
	}

	@Test
	@DisplayName("고객이 좋아요를 취소하면 200과 현재 좋아요 수를 반환한다")
	void unlikeProduct_returns200() throws Exception {
		given(productLikeService.unlikeProduct(CUSTOMER_ID, 100L)).willReturn(ProductLikeResponse.of(100L, false, 2));

		mockMvc.perform(delete("/customer/products/100/likes").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data.liked").value(false))
			.andExpect(jsonPath("$.data.likeCount").value(2));
	}

	@Test
	@DisplayName("비로그인 사용자는 401, 셀러는 403으로 좋아요할 수 없다")
	void likeProduct_guestOrSeller_isRejected() throws Exception {
		mockMvc.perform(post("/customer/products/100/likes"))
			.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/customer/products/100/likes").with(loginAs(1L, UserRole.SELLER)))
			.andExpect(status().isForbidden());
		then(productLikeService).shouldHaveNoInteractions();
	}

	// JwtAuthFilter 가 만드는 것과 같은 형태(AuthUser principal + ROLE_ 권한)로 로그인 상태를 만든다
	private RequestPostProcessor loginAs(Long userId, UserRole role) {
		AuthUser authUser = new AuthUser(userId, role, null);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
	}
}
