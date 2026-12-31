package com.kimkimkimjeonjeoni.domain.claim.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimCreateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimEstimateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimSearchRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimCreateResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimDetailResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimEstimateResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimListResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.ClaimWithdrawResponse;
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
		@RequestHeader("Idempotency-Key")
		UUID idempotencyKey,
		@Valid
		@RequestBody
		ClaimCreateRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(claimService.createClaim(authUser.getId(), idempotencyKey, request)));
	}

	// 클레임 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<ClaimListResponse>>> findClaimList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@ModelAttribute
		ClaimSearchRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(claimService.findClaimList(authUser.getId(), request)));
	}

	// 클레임 상세 조회
	@GetMapping("/{claimId}")
	public ResponseEntity<ApiResponse<ClaimDetailResponse>> findClaim(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long claimId) {
		return ResponseEntity.ok(ApiResponse.ok(claimService.findClaim(authUser.getId(), claimId)));
	}

	// 클레임 예상 환불 금액 조회 (클레임 요청 전 미리보기용, 저장 X)
	@PostMapping("/estimate")
	public ResponseEntity<ApiResponse<ClaimEstimateResponse>> findClaimEstimate(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		ClaimEstimateRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(claimService.findClaimEstimate(authUser.getId(), request)));
	}

	// 클레임 철회
	@PatchMapping("/{claimId}/withdraw")
	public ResponseEntity<ApiResponse<ClaimWithdrawResponse>> withdrawClaim(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long claimId) {
		return ResponseEntity.ok(ApiResponse.ok(claimService.withdrawClaim(authUser.getId(), claimId)));
	}
}
