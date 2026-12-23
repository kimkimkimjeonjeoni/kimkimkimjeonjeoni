package com.kimkimkimjeonjeoni.domain.review.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CreateReviewRequest {

	@NotNull(message = "주문 상품 ID는 필수입니다.")
	private Long orderItemId;

	@NotNull(message = "상품 ID는 필수입니다.")
	private Long productId;

	@NotNull(message = "평점은 필수입니다.")
	@Min(value = 1, message = "평점은 1점 이상이어야 합니다.")
	@Max(value = 5, message = "평점은 5점 이하여야 합니다.")
	private Integer rating;

	@NotBlank(message = "리뷰 내용은 필수입니다.")
	@Size(max = 1000, message = "리뷰 내용은 1000자 이내여야 합니다.")
	private String content;

	public CreateReviewRequest(Long orderItemId, Long productId, Integer rating, String content) {
		this.orderItemId = orderItemId;
		this.productId = productId;
		this.rating = rating;
		this.content = content;
	}
}
