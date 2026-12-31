package com.kimkimkimjeonjeoni.domain.customer.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.enums.UserRole;
import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CustomerErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.jwt.RefreshTokenRepository;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.AdminCustomerStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.AdminCustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.AdminCustomerListGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.AdminCustomerStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.CustomerStatus;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.kimkimkimjeonjeoni.domain.customer.repository.CustomerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminCustomerService {

	private final CustomerRepository customerRepository;
	private final RefreshTokenRepository refreshTokenRepository;

	// 관리자 회원 상세 조회 (탈퇴한 회원도 조회 가능)
	public AdminCustomerGetResponse findCustomer(Long customerId) {

		// 1. 존재하는 회원 id 인지
		Customer customer = customerRepository.findById(customerId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		AdminCustomerGetResponse response = AdminCustomerGetResponse.from(customer);

		return response;
	}

	// 관리자 회원 목록 조회 및 검색
	public PageResponse<AdminCustomerListGetResponse> findCustomerList(String keyword, GradeName grade,
		Sort.Direction direction, int page) {

		// 1. page 설정 (정렬은 repository에서 처리)
		Pageable pageable = PageRequest.of(page, 20);

		// 2. 조건에 맞는 회원 조회
		Page<Customer> customerPage = customerRepository.findCustomerList(keyword, grade, direction, pageable);

		// 3. dto 변환
		Page<AdminCustomerListGetResponse> responsePage = customerPage
			.map(customer -> AdminCustomerListGetResponse.from(customer));

		// 4. 공통 페이지 응답으로 감쌈
		PageResponse<AdminCustomerListGetResponse> response = PageResponse.from(responsePage);

		return response;
	}

	// 관리자 회원 상태 변경
	@Transactional
	public AdminCustomerStatusUpdateResponse updateCustomerStatus(Long customerId,
		AdminCustomerStatusUpdateRequest request) {

		// 1. customerid가 존재하는지
		Customer customer = customerRepository.findById(customerId)
			.orElseThrow(() -> new BusinessException(CustomerErrorCode.CUSTOMER_NOT_FOUND));

		// 2. customer status == request의 status 같으면 에러
		if (customer.getStatus() == request.getStatus()) {
			throw new BusinessException(CustomerErrorCode.SAME_AS_CURRENT_STATUS);
		}

		// 3. 변경 및 저장
		customer.updateStatus(request.getStatus());

		// + 정지할 경우 Refresh token redis에서 삭제
		if (request.getStatus() == CustomerStatus.SUSPENDED) {
			refreshTokenRepository.remove(UserRole.CUSTOMER, customerId);
		}

		// 4. dto 변환
		AdminCustomerStatusUpdateResponse response = AdminCustomerStatusUpdateResponse.from(customer);

		return response;
	}
}
