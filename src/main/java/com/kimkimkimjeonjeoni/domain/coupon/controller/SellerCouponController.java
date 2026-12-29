package com.kimkimkimjeonjeoni.domain.coupon.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponCreateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponStatusUpdateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponDetailResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.CouponService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 셀러(마켓) 쿠폰: 로그인한 셀러의 브랜드 쿠폰만 다룬다
@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/coupons")
public class SellerCouponController {

	private final CouponService couponService;

	@PostMapping
	@AdminLog(action = "COUPON_CREATE", targetType = "COUPON", targetIdField = "couponId")
	public ResponseEntity<ApiResponse<CouponCreateResponse>> createCoupon(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CouponCreateRequest request) {
		CouponCreateResponse response = couponService.createSellerCoupon(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CouponListResponse>>> findCouponList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(couponService.findSellerCouponList(authUser.getId(), pageable)));
	}

	@GetMapping("/{couponId}")
	public ResponseEntity<ApiResponse<CouponDetailResponse>> findCoupon(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long couponId) {
		return ResponseEntity.ok(ApiResponse.ok(couponService.findSellerCoupon(authUser.getId(), couponId)));
	}

	@PatchMapping("/{couponId}/status")
	@AdminLog(action = "COUPON_STOP", targetType = "COUPON", targetIdParam = "couponId")
	public ResponseEntity<ApiResponse<CouponStatusUpdateResponse>> updateCouponStatus(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long couponId,
		@Valid
		@RequestBody
		CouponStatusUpdateRequest request) {
		return ResponseEntity.ok(
			ApiResponse.ok(couponService.updateSellerCouponStatus(authUser.getId(), couponId, request)));
	}
}
