package com.kimkimkimjeonjeoni.common.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servletapi.SecurityContextHolderAwareRequestFilter;

import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtAuthFilter;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true)
public class SecurityConfig {

	// 만료된 토큰이 헤더에 남아 있어도 다시 로그인, 회원가입 할 수 있도록 필터에서 제외한다.
	public static final String[] AUTH_WHITELIST = {
		"/seller/auth/signup", "/seller/auth/password/verify", "/seller/auth/login", "/seller/auth/reissue",
		"/seller/auth/logout", "/seller/auth/logout", "/seller/auth/password",
		"/customer/auth/signup", "/customer/auth/login", "/customer/auth/reissue", "/customer/auth/logout",
		"/admin/auth/login", "/admin/auth/reissue", "/admin/auth/logout",
		"/ws/**", "/error"
	};

	public static final String[] PUBLIC_GET_URLS = {
		"/customer/v1/products/search", "/customer/v2/products/search",
		"/customer/search/popular-keywords", "/customer/products", "/customer/products/*",
		"/customer/products/*/reviews",
		"/time-sales/current", "/coupon-events", "/brands/*/coupons",
		// 카테고리 트리는 비로그인·고객·셀러(상품 등록)·관리자 모두 필요하다
		"/customer/categories", "/customer/brands", "/customer/brands/*",
		// 등급 정책 목록
		"/customer/grades",
		"/customer/categories", "/customer/categories/popular", "/customer/brands", "/customer/brands/*",
		// ALB가 서버 상태를 확인하는 주소 (다른 actuator 주소는 열지 않는다)
		"/actuator/health"
	};

	private final JwtUtil jwtUtil;
	private final SecurityErrorResponder securityErrorResponder;
	private final AdminRepository adminRepository;
	private final SellerRepository sellerRepository;

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
		return httpSecurity
			.csrf(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.addFilterBefore(new JwtAuthFilter(jwtUtil, securityErrorResponder, adminRepository, sellerRepository),
				SecurityContextHolderAwareRequestFilter.class)
			.exceptionHandling(exception -> exception
				// 토큰 없이 보호된 URL에 접근: 401
				.authenticationEntryPoint((request, response, authException) -> {
					log.warn("Unauthorized: {} {}", request.getMethod(), request.getRequestURI());
					securityErrorResponder.write(response, AuthErrorCode.UNAUTHORIZED);
				})
				// 인증은 됐지만 URL 권한 부족 (예: SELLER가 /admin/** 접근): 403
				// @Secured, @PreAuthorize 권한 부족은 GlobalExceptionHandler가 처리한다
				.accessDeniedHandler((request, response, accessDeniedException) -> {
					log.warn("Access denied: {} {}", request.getMethod(), request.getRequestURI());
					securityErrorResponder.write(response, AuthErrorCode.FORBIDDEN);
				}))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers(AUTH_WHITELIST)
				.permitAll()
				// 검색, 상품, 카테고리, 브랜드, 리뷰, 등급 정책 조회는 비로그인도 가능 (GET만 허용)
				.requestMatchers(HttpMethod.GET, PUBLIC_GET_URLS)
				.permitAll()
				.requestMatchers(HttpMethod.POST, "/webhooks/portone")
				.permitAll()
				.requestMatchers("/seller/**").hasRole("SELLER")
				// 관리자 세부 역할 (구체적인 규칙을 /admin/** 보다 먼저 적는다)
				.requestMatchers("/admin/logs/**", "/admin/accounts/**").hasRole("SUPER")
				// 회원 조회는 모든 관리자, 상태 변경은 SUPER, OPERATOR만 가능
				.requestMatchers(HttpMethod.PATCH, "/admin/customers/*/status")
				.hasAnyRole("SUPER", "OPERATOR")
				.requestMatchers("/admin/coupons/**", "/admin/coupon-events/**", "/admin/time-sales/**",
					"/admin/categories/**", "/admin/products/**", "/admin/sellers/**",
					"/admin/webhook-events/**", "/admin/payment-issues/**")
				.hasAnyRole("SUPER", "OPERATOR")
				.requestMatchers("/admin/**").hasRole("ADMIN")
				.requestMatchers("/customer/**").hasRole("CUSTOMER")
				// 위 규칙에 없는 나머지 요청은 로그인만 하면 허용
				.anyRequest().authenticated())
			.build();
	}

}
