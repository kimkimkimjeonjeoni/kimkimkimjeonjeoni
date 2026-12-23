package com.kimkimkimjeonjeoni.domain.coupon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponIssueRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponIssueResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/user-coupons")
public class CustomerCouponController {

	private final CustomerCouponService customerCouponService;

	@PostMapping
	public ResponseEntity<ApiResponse<CouponIssueResponse>> issueCoupon(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CouponIssueRequest request) {
		CouponIssueResponse response = customerCouponService.issueCoupon(authUser.getId(), request.getCouponId());
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}
}
