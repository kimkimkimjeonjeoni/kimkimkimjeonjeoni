package com.kimkimkimjeonjeoni.domain.product.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.security.AuthUser;

// 정렬 필드 오류는 쿼리를 만들 때 발생해서 Repository 를 가짜로 바꾸면 확인할 수 없다
// 실제 MySQL 이 필요하다: docker compose up -d mysql redis 후 실행
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=update")
@AutoConfigureMockMvc
class ProductInvalidSortTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	@DisplayName("셀러 상품 목록을 없는 필드로 정렬하면 400을 반환한다")
	void findMyProductList_unknownSort_returns400() throws Exception {
		mockMvc.perform(get("/seller/products?sort=unknown").with(loginAs(UserRole.SELLER, "ROLE_SELLER")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"));
	}

	@Test
	@DisplayName("관리자 상품 목록을 없는 필드로 정렬하면 400을 반환한다")
	void findProductList_unknownSort_returns400() throws Exception {
		mockMvc
			.perform(get("/admin/products?sort=unknown").with(loginAs(UserRole.ADMIN, "ROLE_ADMIN", "ROLE_OPERATOR")))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("COMMON-001"));
	}

	private RequestPostProcessor loginAs(UserRole role, String... authorities) {
		AuthUser authUser = new AuthUser(9_000_001L, role, null);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			AuthorityUtils.createAuthorityList(authorities)));
	}
}
