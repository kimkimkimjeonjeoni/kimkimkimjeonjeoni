package com.kimkimkimjeonjeoni.domain.seller.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerSalesResponse;
import com.kimkimkimjeonjeoni.domain.seller.enums.SalesPeriod;
import com.kimkimkimjeonjeoni.domain.seller.service.SellerSalesService;

import lombok.RequiredArgsConstructor;

// 셀러 매출: 로그인한 셀러의 브랜드 주문 상품만 집계한다
@RestController
@RequiredArgsConstructor
@RequestMapping("/seller/sales")
public class SellerSalesController {

	private final SellerSalesService sellerSalesService;

	@GetMapping
	public ResponseEntity<ApiResponse<SellerSalesResponse>> findSales(
		@AuthenticationPrincipal
		AuthUser authUser,
		@RequestParam(defaultValue = "DAILY")
		SalesPeriod period,
		@RequestParam
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
		LocalDate from,
		@RequestParam
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
		LocalDate to) {
		return ResponseEntity.ok(ApiResponse.ok(sellerSalesService.findSales(authUser.getId(), period, from, to)));
	}
}
