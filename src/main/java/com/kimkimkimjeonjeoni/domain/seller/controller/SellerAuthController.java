package com.kimkimkimjeonjeoni.domain.seller.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.request.SellerSignupRequest;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSignupResponse;
import com.kimkimkimjeonjeoni.domain.seller.service.SellerAuthService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/auth")
public class SellerAuthController {

	private final SellerAuthService sellerAuthService;

	@PostMapping("/signup")
	public ResponseEntity<ApiResponse<SellerSignupResponse>> signup(
		@Valid
		@RequestBody
		SellerSignupRequest request) {
		SellerSignupResponse response = sellerAuthService.signup(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}
}
