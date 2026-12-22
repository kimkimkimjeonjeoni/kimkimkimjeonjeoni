package com.kimkimkimjeonjeoni.domain.review.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.security.AuthUser;
import com.kimkimkimjeonjeoni.domain.review.dto.request.CreateReviewRequest;
import com.kimkimkimjeonjeoni.domain.review.dto.request.UpdateReviewRequest;
import com.kimkimkimjeonjeoni.domain.review.dto.response.ReviewResponse;
import com.kimkimkimjeonjeoni.domain.review.service.ReviewService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/customers")
public class ReviewController {

	private final ReviewService reviewService;

	// 리뷰 작성
	@PostMapping("/reviews")
	public ResponseEntity<ApiResponse<ReviewResponse>> createReview(
		@AuthenticationPrincipal
		AuthUser authUser,
		@Valid
		@RequestBody
		CreateReviewRequest request) {
		ReviewResponse response = reviewService.createReview(authUser.getId(), request);
		return ResponseEntity.status(HttpStatus.CREATED)
			.body(ApiResponse.created(response));
	}

	// 리뷰 조회
	@GetMapping("/products/{productId}/reviews")
	public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getProductReviews(
		@PathVariable
		Long productId,
		@PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(reviewService.getProductReviews(productId, pageable)));
	}

	// 내 리뷰 조회
	@GetMapping("/reviews/me")
	public ResponseEntity<ApiResponse<Page<ReviewResponse>>> getMyReviews(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(reviewService.getMyReviews(authUser.getId(), pageable)));
	}

	// 리뷰 수정
	@PatchMapping("/reviews/{reviewId}")
	public ResponseEntity<ApiResponse<ReviewResponse>> updateReview(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long reviewId,
		@Valid
		@RequestBody
		UpdateReviewRequest request) {
		return ResponseEntity.ok(ApiResponse.ok(reviewService.updateReview(authUser.getId(), reviewId, request)));
	}

	// 리뷰 삭제
	@DeleteMapping("/reviews/{reviewId}")
	public ResponseEntity<ApiResponse<Void>> deleteReview(
		@AuthenticationPrincipal
		AuthUser authUser,
		@PathVariable
		Long reviewId) {
		reviewService.deleteReview(authUser.getId(), reviewId);
		return ResponseEntity.ok(ApiResponse.ok());
	}
}
