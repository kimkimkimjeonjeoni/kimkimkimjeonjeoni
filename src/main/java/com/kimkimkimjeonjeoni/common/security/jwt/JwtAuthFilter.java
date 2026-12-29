package com.kimkimkimjeonjeoni.common.security.jwt;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AdminErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.SellerErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.SecurityConfig;
import com.kimkimkimjeonjeoni.common.security.SecurityErrorResponder;
import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;
import com.kimkimkimjeonjeoni.domain.admin.repository.AdminRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

	private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

	// 속성
	private final JwtUtil jwtUtil;
	private final SecurityErrorResponder securityErrorResponder;
	private final AdminRepository adminRepository;
	private final SellerRepository sellerRepository;

	// 생성자
	public JwtAuthFilter(JwtUtil jwtUtil, SecurityErrorResponder securityErrorResponder,
		AdminRepository adminRepository, SellerRepository sellerRepository) {
		this.jwtUtil = jwtUtil;
		this.securityErrorResponder = securityErrorResponder;
		this.adminRepository = adminRepository;
		this.sellerRepository = sellerRepository;
	}

	// 화이트리스트(로그인/ 회원가입: 토큰 상태와 상관없이 항상 열려 있어야 함) URL은 토큰 검사를 하지 않음
	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String requestUri = request.getRequestURI();
		return Arrays.stream(SecurityConfig.AUTH_WHITELIST)
			.anyMatch(pattern -> PATH_MATCHER.match(pattern, requestUri));
	}

	// 공개 GET 경로인지 확인
	private boolean isPublicRequest(HttpServletRequest request) {
		if (!HttpMethod.GET.matches(request.getMethod())) {
			return false;
		}
		String requestUri = request.getRequestURI();
		return Arrays.stream(SecurityConfig.PUBLIC_GET_URLS)
			.anyMatch(pattern -> PATH_MATCHER.match(pattern, requestUri));
	}

	// 토큰 검사 시 오류가 나면 url 경로가 공개인지 아닌지 확인 / 공개 url -> 통과 아니면 에러 응답
	private void handleInvalidToken(HttpServletRequest request, HttpServletResponse response,
		FilterChain filterChain, ErrorCode errorCode) throws ServletException, IOException {
		if (isPublicRequest(request)) {
			filterChain.doFilter(request, response);
			return;
		}
		securityErrorResponder.write(response, errorCode);
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
		FilterChain filterChain) throws ServletException, IOException {

		// 토큰 있는지 없는지 검사
		String authorizationHeader = request.getHeader("Authorization");

		// 토큰 없는 요청은 AuthorizationFilter에서 검사
		if (authorizationHeader == null || authorizationHeader.isBlank()) {
			filterChain.doFilter(request, response);
			return;
		}

		// "Bearer "로 시작하지 않으면 잘못된 토큰
		if (!authorizationHeader.startsWith(JwtUtil.BEARER_PREFIX)) {
			log.warn("Invalid JWT token, Bearer 형식이 아닙니다.");
			handleInvalidToken(request, response, filterChain, AuthErrorCode.INVALID_TOKEN);
			return;
		}

		// 토큰 o -> 유효한지 검사
		AuthUser authUser;
		try {
			String jwt = authorizationHeader.substring(JwtUtil.BEARER_PREFIX.length());
			Claims claims = jwtUtil.extractClaims(jwt);

			if (!jwtUtil.isAccessToken(claims)) {
				log.warn("Invalid JWT token, 액세스 토큰이 아닙니다.");
				securityErrorResponder.write(response, AuthErrorCode.INVALID_TOKEN);
				return;
			}

			// 토큰 유효 -> 어떤 정보를 가지고 있는지 확인 및 AuthUser에 저장
			Long userId = Long.parseLong(claims.getSubject());
			UserRole userRole = jwtUtil.extractUserRole(claims);
			AdminRole adminRole = jwtUtil.extractAdminRole(claims);
			authUser = new AuthUser(userId, userRole, adminRole);

		} catch (ExpiredJwtException e) {
			log.warn("Expired JWT token, 만료된 JWT 토큰입니다.");
			handleInvalidToken(request, response, filterChain, AuthErrorCode.EXPIRED_TOKEN);
			return;
		} catch (JwtException | IllegalArgumentException | NullPointerException e) {
			// 서명 위조, 형식 오류, subject/role 값이 이상한 경우
			log.warn("Invalid JWT token, 유효하지 않은 JWT 토큰입니다: {}", e.getMessage());
			handleInvalidToken(request, response, filterChain, AuthErrorCode.INVALID_TOKEN);
			return;
		}

		// 한 사용자가 권한을 여러 개 가질 수 있어서 List로 감쌈
		List<SimpleGrantedAuthority> authorities = new ArrayList<>();
		authorities.add(new SimpleGrantedAuthority("ROLE_" + authUser.getUserRole().name()));

		// 관리자는 토큰의 adminRole 유무와 상관없이 DB에서 현재 상태와 권한을 확인
		if (authUser.getUserRole() == UserRole.ADMIN) {
			Admin admin = adminRepository.findById(authUser.getId()).orElse(null);

			// 관리자 x
			if (admin == null) {
				handleInvalidToken(request, response, filterChain, AuthErrorCode.INVALID_TOKEN);
				return;
			}

			// 관리자 o -> 활성 상태인지 확인
			if (admin.getStatus() != AdminStatus.ACTIVE) {
				handleInvalidToken(request, response, filterChain, AdminErrorCode.INACTIVE_ADMIN);
				return;
			}

			// authUser 새로 등록
			authUser = new AuthUser(admin.getId(), UserRole.ADMIN, admin.getRole());

			// 세부 역할(SUPER, OPERATOR, CS)도 권한으로 등록
			authorities.add(new SimpleGrantedAuthority("ROLE_" + admin.getRole().name()));
		}

		// 셀러는 정지되면 이미 발급된 access token도 바로 막히도록 DB에서 현재 상태를 확인
		if (authUser.getUserRole() == UserRole.SELLER) {
			Seller seller = sellerRepository.findById(authUser.getId()).orElse(null);

			// 셀러 x
			if (seller == null) {
				handleInvalidToken(request, response, filterChain, AuthErrorCode.INVALID_TOKEN);
				return;
			}

			// 셀러 o -> 승인된 상태인지 확인
			if (seller.getStatus() != SellerStatus.APPROVED) {
				handleInvalidToken(request, response, filterChain, SellerErrorCode.INACTIVE_SELLER);
				return;
			}
		}

		// spring Security에 등록하기
		SecurityContextHolder.getContext()
			.setAuthentication(new UsernamePasswordAuthenticationToken(authUser, null, authorities));

		// 토큰 검사가 끝난 뒤에 다음 필터로 넘긴다 (뒤쪽에서 난 예외를 토큰 에러로 착각하지 않도록 try 밖에서 호출)
		filterChain.doFilter(request, response);
	}

}
