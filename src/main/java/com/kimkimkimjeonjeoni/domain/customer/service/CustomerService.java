package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerNicknameUpdateRequest;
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

}
