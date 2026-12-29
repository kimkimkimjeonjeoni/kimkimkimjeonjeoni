package com.kimkimkimjeonjeoni.infra.portone.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.infra.portone.config.PortOneProperties;
import com.kimkimkimjeonjeoni.infra.portone.dto.PortOneConfigResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class PortOneConfigController {

	private final PortOneProperties portOneProperties;

	// PortOne 결제창 설정 조회(storeId, channelKey)
	@GetMapping("/customer/payments/config")
	public ResponseEntity<ApiResponse<PortOneConfigResponse>> findPortOneConfig() {
		return ResponseEntity.ok(ApiResponse.ok(PortOneConfigResponse.from(portOneProperties)));
	}
}
