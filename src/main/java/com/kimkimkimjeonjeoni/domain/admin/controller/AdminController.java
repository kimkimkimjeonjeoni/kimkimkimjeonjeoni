package com.kimkimkimjeonjeoni.domain.admin.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.admin.dto.response.AdminGetResponse;
import com.kimkimkimjeonjeoni.domain.admin.service.AdminService;

import lombok.RequiredArgsConstructor;

// 모든 관리자가 접속 가능한 uri
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/me")
public class AdminController {

	private final AdminService adminService;

	// 본인 조회
	@GetMapping
	public ResponseEntity<ApiResponse<AdminGetResponse>> findAdmin(
		@AuthenticationPrincipal
		AuthUser authUser) {

		AdminGetResponse response = adminService.findAdmin(authUser);

		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
