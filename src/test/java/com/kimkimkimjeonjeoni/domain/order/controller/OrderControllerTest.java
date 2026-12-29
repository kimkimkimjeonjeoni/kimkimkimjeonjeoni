package com.kimkimkimjeonjeoni.domain.order.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.UUID;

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
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.order.facade.OrderFacade;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@WebMvcTest(controllers = OrderController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class OrderControllerTest {

	private static final Long CUSTOMER_ID = 5L;

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private OrderFacade orderFacade;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	private static final String BODY = "{\"cartItemIds\": [1], \"expectedPaymentAmount\": 1000}";

	@Test
	@DisplayName("Idempotency-Key 헤더와 함께 주문하면 201을 반환한다")
	void createOrder_withIdempotencyKey_returns201() throws Exception {
		UUID key = UUID.randomUUID();

		mockMvc.perform(post("/customer/orders").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER))
			.header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isCreated());

		then(orderFacade).should().createOrder(eq(CUSTOMER_ID), eq(key), any());
	}

	@Test
	@DisplayName("Idempotency-Key 헤더가 없거나 UUID가 아니면 400을 반환한다")
	void createOrder_missingOrInvalidIdempotencyKey_returns400() throws Exception {
		mockMvc.perform(post("/customer/orders").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER))
			.contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isBadRequest());
		mockMvc.perform(post("/customer/orders").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER))
			.header("Idempotency-Key", "not-a-uuid").contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isBadRequest());

		then(orderFacade).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("비로그인 사용자는 401, 셀러는 403으로 주문할 수 없다")
	void createOrder_guestOrSeller_isRejected() throws Exception {
		mockMvc.perform(post("/customer/orders")
			.header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/customer/orders").with(loginAs(1L, UserRole.SELLER))
			.header("Idempotency-Key", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(BODY))
			.andExpect(status().isForbidden());

		then(orderFacade).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("주문 목록의 페이지는 0부터 시작하고, 생략하면 첫 페이지를 조회한다")
	void findOrderList_pageStartsFromZero() throws Exception {
		mockMvc.perform(get("/customer/orders").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isOk());
		mockMvc.perform(get("/customer/orders").param("page", "1").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isOk());

		then(orderFacade).should()
			.findOrderList(eq(CUSTOMER_ID), argThat(request -> request.toPageable().getOffset() == 0));
		then(orderFacade).should()
			.findOrderList(eq(CUSTOMER_ID), argThat(request -> request.toPageable().getOffset() == 10));
	}

	@Test
	@DisplayName("주문 목록의 페이지가 음수이면 400을 반환한다")
	void findOrderList_negativePage_returns400() throws Exception {
		mockMvc.perform(get("/customer/orders").param("page", "-1").with(loginAs(CUSTOMER_ID, UserRole.CUSTOMER)))
			.andExpect(status().isBadRequest());

		then(orderFacade).shouldHaveNoInteractions();
	}

	// JwtAuthFilter 가 만드는 것과 같은 형태(AuthUser principal + ROLE_ 권한)로 로그인 상태를 만든다
	private RequestPostProcessor loginAs(Long userId, UserRole role) {
		AuthUser authUser = new AuthUser(userId, role, null);
		return authentication(new UsernamePasswordAuthenticationToken(authUser, null,
			List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
	}
}
