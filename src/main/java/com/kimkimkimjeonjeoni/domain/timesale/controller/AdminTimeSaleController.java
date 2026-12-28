package com.kimkimkimjeonjeoni.domain.timesale.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.adminlog.annotation.AdminLog;
import com.kimkimkimjeonjeoni.domain.timesale.dto.request.TimeSaleCreateRequest;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleCreateResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleDetailResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleListResponse;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/time-sales")
public class AdminTimeSaleController {

	private final TimeSaleService timeSaleService;

	@PostMapping
	@AdminLog(action = "TIME_SALE_CREATE", targetType = "TIME_SALE", targetIdField = "timeSaleId")
	public ResponseEntity<ApiResponse<TimeSaleCreateResponse>> createTimeSale(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		TimeSaleCreateRequest request) {
		TimeSaleCreateResponse response = timeSaleService.createTimeSale(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<TimeSaleListResponse>>> findTimeSaleList(
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(timeSaleService.findTimeSaleList(pageable)));
	}

	@GetMapping("/{timeSaleId}")
	public ResponseEntity<ApiResponse<TimeSaleDetailResponse>> findTimeSale(
		@PathVariable
		Long timeSaleId) {
		return ResponseEntity.ok(ApiResponse.ok(timeSaleService.findTimeSale(timeSaleId)));
	}
}
