package com.kimkimkimjeonjeoni.domain.review.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.review.entity.Review;

import lombok.Getter;

@Getter
public class ReviewResponse {

	private final Long id;
	private final Long orderItemId;
	private final Long productId;
	private final Long memberId;
	private final Integer rating;
	private final String content;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;

	public ReviewResponse(
		Long id,
		Long orderItemId,
		Long productId,
		Long memberId,
		Integer rating,
		String content,
		LocalDateTime createdAt,
		LocalDateTime updatedAt
	) {
		this.id = id;
		this.orderItemId = orderItemId;
		this.productId = productId;
		this.memberId = memberId;
		this.rating = rating;
		this.content = content;
		this.createdAt = createdAt;
		this.updatedAt = updatedAt;
	}

	public static ReviewResponse from(Review review) {
		return new ReviewResponse(
			review.getId(),
			review.getOrderItemId(),
			review.getProductId(),
			review.getMemberId(),
			review.getRating(),
			review.getContent(),
			review.getCreatedAt(),
			review.getUpdatedAt()
		);
	}
}
