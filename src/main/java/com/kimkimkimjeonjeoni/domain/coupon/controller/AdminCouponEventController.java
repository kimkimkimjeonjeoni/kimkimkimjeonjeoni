package com.kimkimkimjeonjeoni.domain.coupon.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponEventCreateRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponEventCreateResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponEventListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.CouponService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/coupon-events")
public class AdminCouponEventController {

	private final CouponService couponService;

	@PostMapping
	@AdminLog(action = "COUPON_EVENT_CREATE", targetType = "COUPON_EVENT", targetIdField = "couponEventId")
	public ResponseEntity<ApiResponse<CouponEventCreateResponse>> createCouponEvent(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CouponEventCreateRequest request) {
		CouponEventCreateResponse response = couponService.createCouponEvent(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CouponEventListResponse>>> findCouponEventList(
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(couponService.findCouponEventList(pageable)));
	}
}
