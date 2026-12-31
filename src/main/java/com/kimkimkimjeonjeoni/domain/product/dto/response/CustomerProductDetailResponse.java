package com.kimkimkimjeonjeoni.domain.product.dto.response;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

// 상세 전용 응답: 목록·검색 응답은 1분 동안 캐시되므로 계속 바뀌는 타임세일 정보는 여기에만 담는다
@Getter
@Builder(access = AccessLevel.PRIVATE)
public class CustomerProductDetailResponse {

	private final Long id;
	private final Long brandId;
	private final Long categoryId;
	private final String name;
	// 정가
	private final long price;
	// 타임세일 중이 아니면 둘 다 null
	private final Long salePrice;
	private final Integer saleRemainingQuantity;
	private final String description;
	private final boolean soldOut;
	private final int likeCount;
	private final String thumbnailUrl;

	// timeSale: 적용할 타임세일이 없으면 null
	public static CustomerProductDetailResponse from(Product product, TimeSaleOrderInfo timeSale) {
		return CustomerProductDetailResponse.builder()
			.id(product.getId())
			.brandId(product.getBrandId())
			.categoryId(product.getCategoryId())
			.name(product.getName())
			.price(product.getPrice())
			.salePrice(timeSale == null ? null : timeSale.getSalePrice())
			.saleRemainingQuantity(timeSale == null ? null : timeSale.getRemainingQuantity())
			.description(product.getDescription())
			.soldOut(product.isSoldOut())
			.likeCount(product.getLikeCount())
			.thumbnailUrl(product.getThumbnailUrl())
			.build();
	}
}
