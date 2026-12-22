package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CustomerService {

	private final CustomerRepository customerRepository;

	// 내 정보 조회
	public CustomerGetResponse getCustomer(AuthUser authUser) {

		// 1. 존재하는 id 인지 (탈퇴시 조회 x)
		Customer customer = customerRepository.findByIdAndDeletedAtIsNull(authUser.getId())
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.NOT_FOUND_CUSTOMER));

		// 2. dto 반환
		CustomerGetResponse response = CustomerGetResponse.from(customer);

		return response;
	}

}
