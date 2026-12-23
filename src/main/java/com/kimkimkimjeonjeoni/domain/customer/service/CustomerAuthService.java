package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.AuthErrorCode;
import com.kimkimkimjeonjeoni.common.security.jwt.JwtUtil;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerLoginRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerLoginResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CustomerAuthService {

	// 속성
	private final CustomerRepository customerRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtUtil jwtUtil;

	private String dummyHash;

	// 앱 시작 시 자동으로 더미 해시 생성
	@PostConstruct
	void initDummyHash() {
		dummyHash = passwordEncoder.encode("dummy-password-for-timing");
	}

	// 기능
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
		// TODO: refresh token redis 저장
		String refreshToken = jwtUtil.createRefreshToken(customer.getId(), UserRole.CUSTOMER);

		// 4. 로그인 응답
		CustomerLoginResponse response = CustomerLoginResponse.of(customer, accessToken, refreshToken);

		// 5. 반환
		return response;

	}
}
