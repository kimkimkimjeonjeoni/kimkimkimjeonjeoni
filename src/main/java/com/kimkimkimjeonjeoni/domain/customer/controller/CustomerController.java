package com.kimkimkimjeonjeoni.domain.customer.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer")
public class CustomerController {

	// 속성
	private final CustomerService customerService;

	// 생성자

	// 기능
	// 내 정보 조회
	@GetMapping("/me")
	public ResponseEntity<ApiResponse<CustomerGetResponse>> getCustomer(
		@AuthenticationPrincipal
		AuthUser authUser) {

		CustomerGetResponse response = customerService.getCustomer(authUser);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
