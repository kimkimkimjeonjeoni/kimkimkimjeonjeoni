package com.kimkimkimjeonjeoni.domain.payment.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.facade.PaymentIssueAdminFacade;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@WebMvcTest(controllers = PaymentIssueAdminController.class)
@Import({SecurityConfig.class, SecurityErrorResponder.class})
class PaymentIssueAdminControllerTest {

	@Autowired
	private MockMvc mockMvc;
	@MockitoBean
	private PaymentIssueAdminFacade paymentIssueAdminFacade;
	@MockitoBean
	private JwtUtil jwtUtil;
	@MockitoBean
	private AdminRepository adminRepository;
	@MockitoBean
	private SellerRepository sellerRepository;

	@Test
	@DisplayName("상태를 지정하지 않으면 열려 있는 이슈를 조회한다")
	void findPaymentIssueList_defaultsToOpen() throws Exception {
		mockMvc.perform(get("/admin/payment-issues").with(loginAs(AdminRole.OPERATOR))).andExpect(status().isOk());

		then(paymentIssueAdminFacade).should().findPaymentIssueList(eq(PaymentIssueStatus.OPEN), any());
	}

	@Test
	@DisplayName("처리 내용을 적으면 이슈를 닫고, force 를 보내지 않으면 PortOne 확인을 거친다")
	void closePaymentIssue_returns200() throws Exception {
		mockMvc.perform(close("{\"status\": \"RESOLVED\", \"memo\": \"확인함\"}", AdminRole.OPERATOR))
			.andExpect(status().isOk());

		then(paymentIssueAdminFacade).should()
			.updatePaymentIssue(eq(10L), argThat(request -> "확인함".equals(request.getMemo()) && !request.isForce()));
	}

	@ParameterizedTest
	@ValueSource(strings = {"{\"status\": \"RESOLVED\"}",
		"{\"status\": \"RESOLVED\", \"memo\": \" \", \"force\": true}"})
	@DisplayName("처리 내용이 없으면 400을 반환한다")
	void closePaymentIssue_withoutMemo_returns400(String body) throws Exception {
		mockMvc.perform(close(body, AdminRole.OPERATOR)).andExpect(status().isBadRequest());

		then(paymentIssueAdminFacade).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("운영 관리자는 이슈를 다시 시도할 수 있고, CS 관리자는 할 수 없다 (403)")
	void retryPaymentIssue_onlyOperator() throws Exception {
		mockMvc.perform(post("/admin/payment-issues/10/retries").with(loginAs(AdminRole.CS)))
			.andExpect(status().isForbidden());
		then(paymentIssueAdminFacade).shouldHaveNoInteractions();

		mockMvc.perform(post("/admin/payment-issues/10/retries").with(loginAs(AdminRole.OPERATOR)))
			.andExpect(status().isOk());
		then(paymentIssueAdminFacade).should().retryPaymentIssue(10L);
	}

	@Test
	@DisplayName("CS 관리자는 이슈를 닫을 수 없다 (403)")
	void closePaymentIssue_byCsAdmin_returns403() throws Exception {
		mockMvc.perform(close("{\"status\": \"RESOLVED\", \"memo\": \"확인함\"}", AdminRole.CS))
			.andExpect(status().isForbidden());

		then(paymentIssueAdminFacade).shouldHaveNoInteractions();
	}

	private RequestBuilder close(String body, AdminRole role) {
		return patch("/admin/payment-issues/10").with(loginAs(role))
			.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	private RequestPostProcessor loginAs(AdminRole role) {
		return authentication(new UsernamePasswordAuthenticationToken(new AuthUser(1L, UserRole.ADMIN, role), null,
			List.of(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_" + role.name()))));
	}
}
