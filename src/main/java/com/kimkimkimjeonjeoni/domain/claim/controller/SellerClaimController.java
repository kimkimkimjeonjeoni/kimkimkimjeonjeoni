package com.kimkimkimjeonjeoni.domain.claim.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimSearchRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.SellerClaimStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimDetailResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimListResponse;
import com.kimkimkimjeonjeoni.domain.claim.dto.response.SellerClaimStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.claim.service.SellerClaimService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/claims")
public class SellerClaimController {

	private final SellerClaimService sellerClaimService;

	// 셀러 클레임 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<SellerClaimListResponse>>> findClaimList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@ModelAttribute
		SellerClaimSearchRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(sellerClaimService.findClaimList(authUser.getId(), request)));
	}

	// 셀러 클레임 상세 조회
	@GetMapping("/{claimId}")
	public ResponseEntity<ApiResponse<SellerClaimDetailResponse>> findClaim(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long claimId) {
		return ResponseEntity.ok(ApiResponse.ok(sellerClaimService.findClaim(authUser.getId(), claimId)));
	}

	// 셀러 클레임 상태 변경
	@PatchMapping("/{claimId}/status")
	public ResponseEntity<ApiResponse<SellerClaimStatusUpdateResponse>> updateClaimStatus(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long claimId,
		@Valid
		@RequestBody
		SellerClaimStatusUpdateRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(sellerClaimService.updateClaimStatus(authUser.getId(), claimId, request)));
	}
}
