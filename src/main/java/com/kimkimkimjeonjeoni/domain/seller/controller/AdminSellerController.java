package com.kimkimkimjeonjeoni.domain.seller.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.seller.dto.response.SellerApplicationListResponse;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;
import com.kimkimkimjeonjeoni.domain.seller.service.AdminSellerService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/sellers")
public class AdminSellerController {

	private final AdminSellerService adminSellerService;

	// 기본은 승인 대기, ?status=REJECTED 등으로 다른 상태도 볼 수 있다. 오래 기다린 신청부터(등록순)
	@GetMapping("/applications")
	public ResponseEntity<ApiResponse<PageResponse<SellerApplicationListResponse>>> findSellerApplicationList(
		@RequestParam(defaultValue = "PENDING")
		SellerStatus status,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(adminSellerService.findSellerApplicationList(status, pageable)));
	}
}
