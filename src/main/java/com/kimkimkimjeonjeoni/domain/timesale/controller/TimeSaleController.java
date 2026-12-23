package com.kimkimkimjeonjeoni.domain.timesale.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.timesale.dto.response.TimeSaleCurrentResponse;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/time-sales")
public class TimeSaleController {

	private final TimeSaleService timeSaleService;

	@GetMapping("/current")
	public ResponseEntity<ApiResponse<List<TimeSaleCurrentResponse>>> findCurrentTimeSaleList() {
		return ResponseEntity.ok(ApiResponse.ok(timeSaleService.findCurrentTimeSaleList()));
	}
}
