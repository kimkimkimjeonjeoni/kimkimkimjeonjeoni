package com.kimkimkimjeonjeoni.domain.review.exception;

import org.springframework.http.HttpStatus;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ReviewErrorCode implements ErrorCode {
	REVIEW_NOT_FOUND("REVIEW-001", "리뷰를 찾을 수 없습니다.", 404),
	DUPLICATE_REVIEW("REVIEW-002", "이미 해당 주문 상품에 대한 리뷰를 작성했습니다.", 409),
	REVIEW_FORBIDDEN("REVIEW-003", "리뷰를 수정하거나 삭제할 권한이 없습니다.", 403),
	INVALID_RATING("REVIEW-004", "평점은 1부터 5 사이의 정수여야 합니다.", 400);

	private final String code;
	private final String message;
	private final int status;
}

