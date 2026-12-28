package com.kimkimkimjeonjeoni.domain.product.controller;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.product.dto.request.ProductSearchRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.response.CustomerProductResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.response.PopularKeywordResponse;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.product.service.PopularKeywordService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductSearchCacheService;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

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
	private PopularKeywordService popularKeywordService;

	@MockitoBean
	private JwtUtil jwtUtil;

	@MockitoBean
	private AdminRepository adminRepository;

	@MockitoBean
	private SellerRepository sellerRepository;

	@BeforeEach
	void setUp() {
		given(customerProductService.findProductSearchList(any(), any())).willReturn(page(1));
		given(productSearchCacheService.findCachedProductSearchList(any(), any())).willReturn(page(1));
		// 스텁을 만들 때의 호출은 검증에서 제외한다
		clearInvocations(customerProductService, productSearchCacheService);
	}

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

	@Test
	@DisplayName("v1 과 v2 모두 검색어를 세고, 비로그인 사용자는 IP 로 구분한다")
	void search_withoutLogin_recordsKeywordByIp() throws Exception {
		mockMvc.perform(get(SEARCH_URL).param("keyword", "티셔츠")).andExpect(status().isOk());
		mockMvc.perform(get("/customer/v2/products/search").param("keyword", "바지")).andExpect(status().isOk());

		then(popularKeywordService).should().createSearchRecord("티셔츠", "GUEST:127.0.0.1");
		then(popularKeywordService).should().createSearchRecord("바지", "GUEST:127.0.0.1");
	}

	@Test
	@DisplayName("로그인한 사용자는 역할과 id 로 구분한다")
	void search_withLogin_recordsKeywordByUser() throws Exception {
		AuthUser authUser = new AuthUser(7L, UserRole.CUSTOMER, null);

		mockMvc.perform(get(SEARCH_URL).param("keyword", "티셔츠")
			.with(authentication(new UsernamePasswordAuthenticationToken(authUser, null, List.of()))))
			.andExpect(status().isOk());

		then(popularKeywordService).should().createSearchRecord("티셔츠", "CUSTOMER:7");
	}

	@Test
	@DisplayName("검색 결과가 없거나 잘못된 요청이면 검색어를 세지 않는다")
	void search_emptyOrInvalid_doesNotRecordKeyword() throws Exception {
		given(customerProductService.findProductSearchList(any(), any())).willReturn(page(0));

		mockMvc.perform(get(SEARCH_URL).param("keyword", "티셔츄")).andExpect(status().isOk());
		mockMvc.perform(get(SEARCH_URL).param("keyword", " ")).andExpect(status().isBadRequest());

		then(popularKeywordService).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("비로그인 사용자도 인기 검색어를 순위대로 조회할 수 있다")
	void findPopularKeywordList_withoutLogin_returnsRanking() throws Exception {
		given(popularKeywordService.findPopularKeywordList()).willReturn(
			List.of(PopularKeywordResponse.of(1, "티셔츠"), PopularKeywordResponse.of(2, "바지")));

		mockMvc.perform(get("/customer/search/popular-keywords"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.data[0].rank").value(1))
			.andExpect(jsonPath("$.data[0].keyword").value("티셔츠"))
			.andExpect(jsonPath("$.data[1].keyword").value("바지"));
	}

	private PageResponse<CustomerProductResponse> page(int count) {
		Product product = Product.create(1L, 10L, 2L, "반소매 티셔츠", 10_000L, "설명", 5, "thumb.png");
		return PageResponse.from(
			new PageImpl<>(List.of(product).subList(0, count), PageRequest.of(0, 10), count),
			CustomerProductResponse::from);
	}
}
