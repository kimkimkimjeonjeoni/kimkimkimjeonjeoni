package com.kimkimkimjeonjeoni.domain.coupon.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.CustomerCouponEventListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/coupon-events")
public class CouponEventController {

	private final CustomerCouponService customerCouponService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<CustomerCouponEventListResponse>>> findCouponEventList(
		@PageableDefault(size = 20, sort = "openAt", direction = Sort.Direction.ASC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(customerCouponService.findCouponEventList(pageable)));
	}
}
