package com.kimkimkimjeonjeoni.domain.review.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "reviews")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

	// rating 최소 최대 별점
	private static final int MIN_RATING = 1;
	private static final int MAX_RATING = 5;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "order_item_id", nullable = false, unique = true)
	private Long orderItemId;

	@Column(name = "product_id", nullable = false)
	private Long productId;

	@Column(name = "member_id", nullable = false)
	private Long memberId;

	@Column(name = "rating", nullable = false)
	private Integer rating;

	@Column(name = "content", nullable = false, length = 1000)
	private String content;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Column(name = "deleted_at")
	private LocalDateTime deletedAt;

	@Builder
	private Review(Long orderItemId, Long productId, Long memberId, Integer rating, String content) {
		validateRating(rating);
		this.orderItemId = orderItemId;
		this.productId = productId;
		this.memberId = memberId;
		this.rating = rating;
		this.content = content;
	}

	public static Review create(Long orderItemId, Long productId, Long memberId, Integer rating, String content) {
		return Review.builder()
			.orderItemId(orderItemId)
			.productId(productId)
			.memberId(memberId)
			.rating(rating)
			.content(content)
			.build();
	}

	public void update(Integer rating, String content) {
		validateRating(rating);
		this.rating = rating;
		this.content = content;
	}

	public boolean isDeleted() {
		return this.deletedAt != null;
	}

	public void softDelete() {
		if (this.deletedAt == null) {
			this.deletedAt = LocalDateTime.now();
		}
	}

	private void validateRating(Integer rating) {
		if (rating == null || rating < MIN_RATING || rating > MAX_RATING) {
			throw new IllegalArgumentException("평점은 1부터 5 사이의 정수여야 합니다.");
		}
	}
}
