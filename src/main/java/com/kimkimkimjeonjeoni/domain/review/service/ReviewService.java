package com.kimkimkimjeonjeoni.domain.review.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.domain.review.dto.request.CreateReviewRequest;
import com.kimkimkimjeonjeoni.domain.review.dto.request.UpdateReviewRequest;
import com.kimkimkimjeonjeoni.domain.review.dto.response.ReviewResponse;
import com.kimkimkimjeonjeoni.domain.review.entity.Review;
import com.kimkimkimjeonjeoni.domain.review.exception.ReviewErrorCode;
import com.kimkimkimjeonjeoni.domain.review.repository.ReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class ReviewService {

	private final ReviewRepository reviewRepository;

	@Transactional
	public ReviewResponse createReview(Long memberId, CreateReviewRequest request) {
		if (reviewRepository.existsByOrderItemId(request.getOrderItemId())) {
			throw new BusinessException(ReviewErrorCode.DUPLICATE_REVIEW);
		}

		Review review = new Review(
			request.getOrderItemId(),
			request.getProductId(),
			memberId,
			request.getRating(),
			request.getContent()
		);

		Review saved = reviewRepository.save(review);
		return ReviewResponse.from(saved);
	}

	public Page<ReviewResponse> getProductReviews(Long productId, Pageable pageable) {
		return reviewRepository.findAllByProductIdAndDeletedAtIsNull(productId, pageable)
			.map(ReviewResponse::from);
	}

	public Page<ReviewResponse> getMyReviews(Long memberId, Pageable pageable) {
		return reviewRepository.findAllByMemberIdAndDeletedAtIsNull(memberId, pageable)
			.map(ReviewResponse::from);
	}

	@Transactional
	public ReviewResponse updateReview(Long memberId, Long reviewId, UpdateReviewRequest request) {
		Review review = reviewRepository.findByIdAndDeletedAtIsNull(reviewId)
			.orElseThrow(() -> new BusinessException(ReviewErrorCode.REVIEW_NOT_FOUND));

		validateOwner(review, memberId);
		review.update(request.getRating(), request.getContent());

		return ReviewResponse.from(review);
	}

	@Transactional
	public void deleteReview(Long memberId, Long reviewId) {
		Review review = reviewRepository.findByIdAndDeletedAtIsNull(reviewId)
			.orElseThrow(() -> new BusinessException(ReviewErrorCode.REVIEW_NOT_FOUND));

		validateOwner(review, memberId);
		review.softDelete();
	}

	// 리뷰 소유자 검증
	private void validateOwner(Review review, Long memberId) {
		if (!review.getMemberId().equals(memberId)) {
			throw new BusinessException(ReviewErrorCode.REVIEW_FORBIDDEN);
		}
	}

}
