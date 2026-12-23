package com.kimkimkimjeonjeoni.domain.product.dto.response;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

// 좋아요·취소 후 화면의 하트 상태와 숫자를 바로 바꿀 수 있게 현재 좋아요 수를 함께 돌려준다
@Getter
@Builder(access = AccessLevel.PRIVATE)
public class ProductLikeResponse {

	private final Long productId;
	private final boolean liked;
	private final int likeCount;

	public static ProductLikeResponse of(Long productId, boolean liked, int likeCount) {
		return ProductLikeResponse.builder()
			.productId(productId)
			.liked(liked)
			.likeCount(likeCount)
			.build();
	}
}
