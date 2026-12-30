package com.kimkimkimjeonjeoni.domain.claim.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/claims")
public class ClaimController {

	private final ClaimService claimService;

	// 클레임 요청
	@PostMapping
	public ResponseEntity<ApiResponse<ClaimCreateResponse>> createClaim(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		ClaimCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(claimService.createClaim(authUser.getId(), request)));
	}

}
