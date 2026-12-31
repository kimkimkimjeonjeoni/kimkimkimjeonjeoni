package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerAddressUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerDeleteRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerNicknameUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerAddressUpdateResponse;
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
		Customer customer = findActiveCustomer(authUser.getId());

		// 2. dto 반환
		CustomerGetResponse response = CustomerGetResponse.from(customer);

		return response;
	}

	// 닉네임 변경
	@Transactional
	public CustomerNicknameUpdateResponse updateNickname(AuthUser authUser, CustomerNicknameUpdateRequest request) {

		// 1. 존재하는 id 인지 (탈퇴시 조회 x)
		Customer customer = findActiveCustomer(authUser.getId());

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
		Customer customer = findActiveCustomerForUpdate(authUser.getId());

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
		Customer customer = findActiveCustomer(authUser.getId());

		// 2. 비밀번호 검증
		if (!(passwordEncoder.matches(request.getPassword(), customer.getPassword()))) {
			throw new BusinessException(CustomerErrorCode.INVALID_CURRENT_PASSWORD);
		}

		// 3. 회원 소프트 삭제
		customer.remove();

		// 4. redis에서 refresh token 삭제
		refreshTokenRepository.remove(UserRole.CUSTOMER, customer.getId());

	}

	// 회원 배송지 변경
	@Transactional
	public CustomerAddressUpdateResponse updateAddress(AuthUser authUser, CustomerAddressUpdateRequest request) {

		// 1. 존재하는 id인지
		Customer customer = findActiveCustomer(authUser.getId());

		// 2. 배송지 변경 및 저장
		customer.updateAddress(request.getAddress());

		// 3. dto 변환
		CustomerAddressUpdateResponse response = CustomerAddressUpdateResponse.from(customer);

		return response;

	}

	// 프로필 사진 변경
	@Transactional
	public String updateProfileImageUrl(Long customerId, String newUrl) {

		// 1. 존재하는 회원인지 (락 걸고 조회 -> 동시 프로필 사진 변경 시 s3에 안 지워지는 파일이 남을 수 있음)
		Customer customer = findActiveCustomerForUpdate(customerId);

		// 2. 기존 프로필 사진 url
		String oldUrl = customer.getProfileImageUrl();

		// 3. 프로필 사진 url 변경
		customer.updateProfileImageUrl(newUrl);

		// 4. 기존 프로필 사진 url 반환
		return oldUrl;
	}

	// 회원 잠금 조회 (비관적 락, 탈퇴 회원 제외)
	private Customer findActiveCustomerForUpdate(Long customerId) {
		return customerRepository.findActiveByIdForUpdate(customerId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));
	}

	// 주문용 회원 정보 조회
	public CustomerOrderInfo findCustomerOrderInfo(Long customerId) {
		return CustomerOrderInfo.from(findActiveCustomer(customerId));
	}

	// 회원 검증
	public Customer findActiveCustomer(Long customerId) {
		return customerRepository.findByIdAndDeletedAtIsNull(customerId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));
	}
}
