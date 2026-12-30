package com.kimkimkimjeonjeoni.domain.seller.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerMeUpdateRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerMeResponse;
import com.kimkimkimjeonjeoni.domain.seller.service.SellerService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 셀러 내 정보: 로그인한 셀러 본인의 정보만 다룬다
@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/me")
public class SellerController {

	private final SellerService sellerService;

	// 내 정보 조회
	@GetMapping
	public ResponseEntity<ApiResponse<SellerMeResponse>> findMe(
		@AuthenticationPrincipal
		AuthUser authUser) {

		SellerMeResponse response = sellerService.findMe(authUser.getId());

		return ResponseEntity.ok(ApiResponse.ok(response));
	}

	// 내 정보 수정 (보낸 필드만)
	@PatchMapping
	public ResponseEntity<ApiResponse<SellerMeResponse>> updateMe(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		SellerMeUpdateRequest request) {

		SellerMeResponse response = sellerService.updateMe(authUser.getId(), request);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
