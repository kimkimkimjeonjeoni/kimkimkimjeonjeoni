package com.kimkimkimjeonjeoni.domain.customer.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerAddressUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerDeleteRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerNicknameUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerPasswordUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerProfileImageUpdateRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.request.CustomerProfileImageUploadUrlRequest;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerAddressUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerGradeGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerNicknameUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerProfileImageUpdateResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.CustomerProfileImageUploadUrlResponse;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerProfileImageService;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.customer.service.GradeService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/me")
public class CustomerController {

	// 속성
	private final CustomerService customerService;
	private final GradeService gradeService;
	private final CustomerProfileImageService customerProfileImageService;

	// 생성자

	// 기능
	// 내 정보 조회
	@GetMapping
	public ResponseEntity<ApiResponse<CustomerGetResponse>> findCustomer(
		@AuthenticationPrincipal
		AuthUser authUser) {

		CustomerGetResponse response = customerService.findCustomer(authUser);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 닉네임 변경
	@PatchMapping("/nickname")
	public ResponseEntity<ApiResponse<CustomerNicknameUpdateResponse>> updateNickname(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CustomerNicknameUpdateRequest request) {
		CustomerNicknameUpdateResponse response = customerService.updateNickname(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 비밀번호 변경
	@PatchMapping("/password")
	public ResponseEntity<ApiResponse<Void>> updatePassword(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CustomerPasswordUpdateRequest request) {
		customerService.updatePassword(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok());
	}

	// 회원 탈퇴
	@DeleteMapping
	public ResponseEntity<ApiResponse<Void>> removeCustomer(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CustomerDeleteRequest request) {
		customerService.removeCustomer(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok());
	}

	// 배송지 변경
	@PatchMapping("/address")
	public ResponseEntity<ApiResponse<CustomerAddressUpdateResponse>> updateAddress(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CustomerAddressUpdateRequest request) {

		CustomerAddressUpdateResponse response = customerService.updateAddress(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 프로필 사진 변경

	// - 1. 프로필 사진 업로드 url 발급
	@PostMapping("/profile-image/upload-url")
	public ResponseEntity<ApiResponse<CustomerProfileImageUploadUrlResponse>> createProfileImageUploadUrl(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CustomerProfileImageUploadUrlRequest request) {
		CustomerProfileImageUploadUrlResponse response = customerProfileImageService.createProfileImageUploadUrl(
			authUser, request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// - 2. 프로필 사진 조회용 url 저장 및 발급
	@PatchMapping("/profile-image")
	public ResponseEntity<ApiResponse<CustomerProfileImageUpdateResponse>> updateProfileImage(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CustomerProfileImageUpdateRequest request) {

		CustomerProfileImageUpdateResponse response = customerProfileImageService.updateProfileImage(authUser, request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 내 등급, 구매 실적, 이번 달 등급 쿠폰
	@GetMapping("/grade")
	public ResponseEntity<ApiResponse<CustomerGradeGetResponse>> findCustomerGrade(
		@AuthenticationPrincipal
		AuthUser authUser) {
		CustomerGradeGetResponse response = gradeService.findCustomerGrade(authUser);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

}
