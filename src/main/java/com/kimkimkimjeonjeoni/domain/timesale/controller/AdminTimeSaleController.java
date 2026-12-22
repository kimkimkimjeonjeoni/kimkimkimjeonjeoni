package com.kimkimkimjeonjeoni.domain.timesale.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/time-sales")
public class AdminTimeSaleController {

	private final TimeSaleService timeSaleService;

	@PostMapping
	public ResponseEntity<ApiResponse<TimeSaleCreateResponse>> createTimeSale(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		TimeSaleCreateRequest request) {
		TimeSaleCreateResponse response = timeSaleService.createTimeSale(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.created(response));
	}
}
