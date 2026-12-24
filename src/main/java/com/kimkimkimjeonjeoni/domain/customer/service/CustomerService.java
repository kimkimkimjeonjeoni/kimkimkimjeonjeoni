package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerDeleteRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerNicknameUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerNicknameUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

	private final CustomerRepository customerRepository;
	private final PasswordEncoder passwordEncoder;
	private final RefreshTokenRepository refreshTokenRepository;

	// 내 정보 조회
	public CustomerGetResponse findCustomer(AuthUser authUser) {

		// 1. 존재하는 id 인지 (탈퇴시 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. dto 반환
		CustomerGetResponse response = CustomerGetResponse.from(customer);

		return response;
	}

	// 닉네임 변경
	@Transactional
	public CustomerNicknameUpdateResponse updateNickname(AuthUser authUser, CustomerNicknameUpdateRequest request) {

		// 1. 존재하는 id 인지 (탈퇴시 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. 닉네임 변경
		customer.updateNickname(request.getNickname());

		customerRepository.flush();

		// 3. dto 반환
		CustomerNicknameUpdateResponse response = CustomerNicknameUpdateResponse.from(customer);

		return response;

	}

	// 비밀번호 변경
	@Transactional
	public void updatePassword(AuthUser authUser, CustomerPasswordUpdateRequest request) {

		// 1. 존재하는 id 인지 (탈퇴한 회원 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. 비밀번호 일치하는 지 확인 (원문, 해시 순)
		if (!passwordEncoder.matches(request.getCurrentPassword(), customer.getPassword())) {
			throw new BusinessException(CustomerErrorCode.INVALID_CURRENT_PASSWORD);
		}

		// 3. 현재 비밀 번호 != 바꿀 비밀번호 확인
		if (request.getCurrentPassword().equals(request.getNewPassword())) {
			throw new BusinessException(CustomerErrorCode.SAME_AS_CURRENT_PASSWORD);
		}

		// 4. 새로운 비밀번호 암호화 및 변경
		String newPassword = passwordEncoder.encode(request.getNewPassword());
		customer.updatePassword(newPassword);

		customerRepository.flush();

		// 5. redis에서 refresh token 삭제
		refreshTokenRepository.remove(UserRole.CUSTOMER, customer.getId());

	}

	// 회원 탈퇴
	@Transactional
	public void removeCustomer(AuthUser authUser, CustomerDeleteRequest request) {

		// 1. 존재하는 id 인지 (탙퇴한 회원 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. 비밀번호 검증
		if (!(passwordEncoder.matches(request.getPassword(), customer.getPassword()))) {
			throw new BusinessException(CustomerErrorCode.INVALID_CURRENT_PASSWORD);
		}

		// 3. 회원 소프트 삭제
		customer.remove();

		// 4. redis에서 refresh token 삭제
		refreshTokenRepository.remove(UserRole.CUSTOMER, customer.getId());

	}

}
