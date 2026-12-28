package com.kimkimkimjeonjeoni.domain.customer.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.domain.customer.dto.response.GradeListGetResponse;
import com.kimkimkimjeonjeoni.domain.customer.service.GradeService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customer/grades")
public class GradeController {

	private final GradeService gradeService;

	// 등급 정책 목록 조회
	@GetMapping
	public ResponseEntity<ApiResponse<List<GradeListGetResponse>>> findGradeList() {

		List<GradeListGetResponse> response = gradeService.findGradeList();

		return ResponseEntity.ok(ApiResponse.ok(response));
	}
}
