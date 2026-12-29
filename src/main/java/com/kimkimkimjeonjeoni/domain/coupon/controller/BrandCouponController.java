package com.kimkimkimjeonjeoni.domain.coupon.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.BrandCouponListResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;

import lombok.RequiredArgsConstructor;

// 브랜드 쿠폰 받기 목록: 로그인 없이 볼 수 있다 (받기는 POST /customer/user-coupons)
@RestController
@RequiredArgsConstructor
@RequestMapping("/brands/{brandId}/coupons")
public class BrandCouponController {

	private final CustomerCouponService customerCouponService;

	@GetMapping
	public ResponseEntity<ApiResponse<List<BrandCouponListResponse>>> findBrandCouponList(
		@PathVariable
		Long brandId) {
		return ResponseEntity.ok(ApiResponse.ok(customerCouponService.findBrandCouponList(brandId)));
	}
}
