package com.kimkimkimjeonjeoni.domain.coupon.controller;

import java.util.List;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.coupon.dto.request.CouponIssueRequest;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CouponIssueResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CustomerCouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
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

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CustomerCouponListResponse>>> findCustomerCouponList(
		@AuthenticationPrincipal
		AuthUser authUser,
		@RequestParam(required = false)
		CustomerCouponStatus status,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(
			ApiResponse.ok(customerCouponService.findCustomerCouponList(authUser.getId(), status, pageable)));
	}

	@GetMapping("/available")
	public ResponseEntity<ApiResponse<List<CustomerCouponListResponse>>> findAvailableCustomerCouponList(
		@AuthenticationPrincipal
		AuthUser authUser) {
		return ResponseEntity
			.ok(ApiResponse.ok(customerCouponService.findAvailableCustomerCouponList(authUser.getId())));
	}
}
