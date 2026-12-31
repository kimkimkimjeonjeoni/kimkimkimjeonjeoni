package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.LoginAttemptPolicy;
import com.kimkimkimjeonjeoni.common.security.LoginAttemptRepository;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenValidator;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLoginRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLogoutRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerSignupRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerTokenReissueRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerLoginResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerSignupResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerTokenReissueResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerAuthService {

	// 속성
	private final CustomerRepository customerRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final LoginAttemptRepository loginAttemptRepository;
	private final RefreshTokenValidator refreshTokenValidator;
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

		// +) 로그인 횟수 count
		loginAttemptRepository.validateAttempt(LoginAttemptPolicy.CUSTOMER, request.getLoginId());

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

		// +) 로그인 횟수 count 초기화
		loginAttemptRepository.remove(LoginAttemptPolicy.CUSTOMER, request.getLoginId());

		// + customer 상태 조회 (상태 suspend -> 로그인 불가)
		validateNotSuspended(customer);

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

		// 1. 토큰 검증 및 userId 반환
		Long userId = refreshTokenValidator.validateToken(request.getRefreshToken(), UserRole.CUSTOMER);

		// 2. 존재하는 userId 인지
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// + customer 상태 조회 (상태 suspend -> 재발급 불가)
		validateNotSuspended(customer);

		// 3. redis에 저장된 토큰값과 비교
		refreshTokenValidator.validateStoredToken(request.getRefreshToken(), UserRole.CUSTOMER, userId);

		// 4. access token, refresh token 새로 발급
		String newAccessToken = jwtUtil.createAccessToken(customer.getId(), UserRole.CUSTOMER);
		String newRefreshToken = jwtUtil.createRefreshToken(customer.getId(), UserRole.CUSTOMER);

		// 5. refresh token redis 저장
		refreshTokenRepository.save(UserRole.CUSTOMER, customer.getId(), newRefreshToken);

		// 6. dto 반환
		CustomerTokenReissueResponse response = CustomerTokenReissueResponse.from(newAccessToken, newRefreshToken);

		return response;
	}

	// 로그아웃
	public void logout(CustomerLogoutRequest request) {

		// 1. 토큰 검증 및 userId 반환
		Long userId = refreshTokenValidator.validateToken(request.getRefreshToken(), UserRole.CUSTOMER);

		// 2. 존재하는 userId 인지
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(userId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 3. redis에 저장된 토큰값과 비교
		refreshTokenValidator.validateStoredToken(request.getRefreshToken(), UserRole.CUSTOMER, userId);

		refreshTokenRepository.remove(UserRole.CUSTOMER, customer.getId());
	}

	private void validateNotSuspended(Customer customer) {
		if (customer.getStatus() == CustomerStatus.SUSPENDED) {
			throw new BusinessException(CustomerErrorCode.SUSPENDED_CUSTOMER);
		}
	}
}
