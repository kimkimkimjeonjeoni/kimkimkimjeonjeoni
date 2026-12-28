package com.kimkimkimjeonjeoni.domain.product.dto.response;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

// 고객용 응답: 승인 상태·반려 사유·정확한 재고 수는 내부 정보라 보여주지 않고 품절 여부만 보여준다
// @JsonCreator: Redis 캐시에 저장한 JSON 을 다시 객체로 만들 때 이 생성자를 쓴다
@Getter
@Builder(access = AccessLevel.PRIVATE)
@AllArgsConstructor(access = AccessLevel.PRIVATE, onConstructor_ = @JsonCreator)
public class CustomerProductResponse {

	private final Long id;
	private final Long brandId;
	private final Long categoryId;
	private final String name;
	private final long price;
	private final String description;
	private final boolean soldOut;
	private final int likeCount;
	private final String thumbnailUrl;

	public static CustomerProductResponse from(Product product) {
		return CustomerProductResponse.builder()
			.id(product.getId())
			.brandId(product.getBrandId())
			.categoryId(product.getCategoryId())
			.name(product.getName())
			.price(product.getPrice())
			.description(product.getDescription())
			.soldOut(product.isSoldOut())
			.likeCount(product.getLikeCount())
			.thumbnailUrl(product.getThumbnailUrl())
			.build();
	}
}
