package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLoginRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLogoutRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerSignupRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerTokenReissueRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerLoginResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerSignupResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerTokenReissueResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerAuthService {

	// 속성
	private final CustomerRepository customerRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	private String dummyHash;

	// 앱 시작 시 자동으로 더미 해시 생성
	@PostConstruct
	void initDummyHash() {
		dummyHash = passwordEncoder.encode("dummy-password-for-timing");
	}

	// 기능

	// 회원가입
	@Transactional
	public CustomerSignupResponse signup(CustomerSignupRequest request) {

		// 1. 존재하는 id 인지 확인
		if (customerRepository.existsByLoginId(request.getLoginId())) {
			throw new BusinessException(CustomerErrorCode.DUPLICATE_LOGIN_ID);
		}

		// 2. 존재하는 email 인지 확인
		if (customerRepository.existsByEmail(request.getEmail())) {
			throw new BusinessException(CustomerErrorCode.DUPLICATE_EMAIL);
		}

		// 3. 존재 x -> 비밀번호 암호화
		String encodePassword = passwordEncoder.encode(request.getPassword());

		// 4. 엔티티 생성 및 저장
		Customer customer = Customer.create(request.getLoginId(), encodePassword, request.getNickname(),
			request.getEmail(), request.getPhone(), request.getAddress());

		customerRepository.save(customer);

		// 5. dto 생성 및 반환
		CustomerSignupResponse response = CustomerSignupResponse.from(customer);

		return response;
	}

	// 회원 로그인
	public CustomerLoginResponse login(CustomerLoginRequest request) {

		// 1. 해당하는 id가 있는지 확인 (탈퇴한 회원 제외) -> 없으면 에러
		Customer customer = customerRepository.findByLoginIdAndDeletedAtIsNull(request.getLoginId())
			.orElse(null);
		if (customer == null) {
			// id가 없어도 비밀번호 비교를 수행해 응답 시간을 맞춤 (응답 시간 차이로 id 존재여부가 드러나는 것 방지)
			passwordEncoder.matches(request.getPassword(), dummyHash);
			throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
		}

		// 2. id o -> password 확인
		if (!passwordEncoder.matches(request.getPassword(), customer.getPassword())) {
			throw new BusinessException(AuthErrorCode.INVALID_CREDENTIALS);
		}

		// 3. password 일치 -> 토큰 발급
		String accessToken = jwtUtil.createAccessToken(customer.getId(), UserRole.CUSTOMER);
		String refreshToken = jwtUtil.createRefreshToken(customer.getId(), UserRole.CUSTOMER);

		// 4. refresh token redis 저장
		refreshTokenRepository.save(UserRole.CUSTOMER, customer.getId(), refreshToken);

		// 5. 로그인 응답
		CustomerLoginResponse response = CustomerLoginResponse.from(customer, accessToken, refreshToken);

		// 6. 반환
		return response;

	}

	// 토큰 재발급
	public CustomerTokenReissueResponse reissueToken(CustomerTokenReissueRequest request) {

		Claims claims;

		// 1. 토큰이 유효한지
		try {
			claims = jwtUtil.extractClaims(request.getRefreshToken());
		} catch (ExpiredJwtException e) {
			throw new BusinessException(AuthErrorCode.EXPIRED_TOKEN);
		} catch (JwtException | IllegalArgumentException e) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		// 2. refresh token인지, 고객 token인지
		if (!jwtUtil.isRefreshToken(claims) || jwtUtil.extractUserRole(claims) != UserRole.CUSTOMER) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		// 3. 존재하는 userId 인지
		Long userId = jwtUtil.extractUserId(claims);
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 4. redis에 저장된 토큰값과 비교
		String refreshToken = refreshTokenRepository.find(UserRole.CUSTOMER, userId)
			.orElseThrow(() -> new BusinessException(AuthErrorCode.INVALID_TOKEN));

		if (!refreshToken.equals(request.getRefreshToken())) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		// 5. access token, refresh token 새로 발급
		String newAccessToken = jwtUtil.createAccessToken(customer.getId(), UserRole.CUSTOMER);
		String newRefreshToken = jwtUtil.createRefreshToken(customer.getId(), UserRole.CUSTOMER);

		// 6. refresh token redis 저장
		refreshTokenRepository.save(UserRole.CUSTOMER, customer.getId(), newRefreshToken);

		// 7. dto 반환
		CustomerTokenReissueResponse response = CustomerTokenReissueResponse.from(newAccessToken, newRefreshToken);

		return response;
	}

	// 로그아웃
	public void logout(CustomerLogoutRequest request) {

		// token이 유효한지
		Claims claims;

		// 1. 토큰이 유효한지
		try {
			claims = jwtUtil.extractClaims(request.getRefreshToken());
		} catch (ExpiredJwtException e) {
			throw new BusinessException(AuthErrorCode.EXPIRED_TOKEN);
		} catch (JwtException | IllegalArgumentException e) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		// 2. refresh token인지, 고객 token인지
		if (!jwtUtil.isRefreshToken(claims) || jwtUtil.extractUserRole(claims) != UserRole.CUSTOMER) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		// 3. 존재하는 userId 인지
		Long userId = jwtUtil.extractUserId(claims);
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 4. redis에 저장된 토큰값과 비교
		String refreshToken = refreshTokenRepository.find(UserRole.CUSTOMER, userId)
			.orElseThrow(() -> new BusinessException(AuthErrorCode.INVALID_TOKEN));

		if (!refreshToken.equals(request.getRefreshToken())) {
			throw new BusinessException(AuthErrorCode.INVALID_TOKEN);
		}

		refreshTokenRepository.remove(UserRole.CUSTOMER, customer.getId());
	}
}
