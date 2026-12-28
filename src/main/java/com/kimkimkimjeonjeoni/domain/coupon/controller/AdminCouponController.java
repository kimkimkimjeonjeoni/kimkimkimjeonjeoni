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
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponStatusUpdateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponUpdateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.CouponService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/coupons")
public class AdminCouponController {

	private final CouponService couponService;

	@PostMapping
	@AdminLog(action = "COUPON_CREATE", targetType = "COUPON", targetIdField = "couponId")
	public ResponseEntity<ApiResponse<CouponCreateResponse>> createCoupon(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CouponCreateRequest request) {
		CouponCreateResponse response = couponService.createPlatformCoupon(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CouponListResponse>>> findCouponList(
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(couponService.findPlatformCouponList(pageable)));
	}

	@AdminLog(action = "COUPON_UPDATE", targetType = "COUPON", targetIdParam = "couponId")
	@PatchMapping("/{couponId}")
	public ResponseEntity<ApiResponse<CouponUpdateResponse>> updateCoupon(
		@PathVariable
		Long couponId,
		@Valid
		@RequestBody
		CouponUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(couponService.updatePlatformCoupon(couponId, request)));
	}

	@AdminLog(action = "COUPON_STOP", targetType = "COUPON", targetIdParam = "couponId")
	@PatchMapping("/{couponId}/status")
	public ResponseEntity<ApiResponse<CouponStatusUpdateResponse>> updateCouponStatus(
		@PathVariable
		Long couponId,
		@Valid
		@RequestBody
		CouponStatusUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(couponService.updatePlatformCouponStatus(couponId, request)));
	}
}
