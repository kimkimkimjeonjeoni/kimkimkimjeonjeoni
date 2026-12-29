package com.kimkimkimjeonjeoni.domain.adminlog.controller;

import java.time.LocalDate;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.adminlog.dto.response.AdminLogListResponse;
import com.kimkimkimjeonjeoni.domain.adminlog.enums.AdminLogActorRole;
import com.kimkimkimjeonjeoni.domain.adminlog.service.AdminLogService;

import lombok.RequiredArgsConstructor;

// 권한: SecurityConfig에서 /admin/logs/**는 SUPER 전용
@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/logs")
public class AdminLogController {

	private final AdminLogService adminLogService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<AdminLogListResponse>>> findAdminLogList(
		@RequestParam(required = false)
		String action,
		@RequestParam(required = false)
		AdminLogActorRole actorRole,
		@RequestParam(required = false)
		Long actorId,
		@RequestParam(required = false)
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
		LocalDate from,
		@RequestParam(required = false)
		@DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
		LocalDate to,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(
			ApiResponse.ok(adminLogService.findAdminLogList(action, actorRole, actorId, from, to, pageable)));
	}
}
