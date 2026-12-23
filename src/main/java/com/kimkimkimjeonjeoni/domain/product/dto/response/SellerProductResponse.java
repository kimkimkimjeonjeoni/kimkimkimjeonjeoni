package com.kimkimkimjeonjeoni.domain.product.dto.response;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

// 셀러용 응답: 승인 상태와 거절 사유를 함께 보여준다
@Getter
@Builder(access = AccessLevel.PRIVATE)
public class SellerProductResponse {

	private final Long id;
	private final Long brandId;
	private final Long categoryId;
	private final String name;
	private final long price;
	private final String description;
	private final int stock;
	private final boolean soldOut;
	private final int likeCount;
	private final ProductStatus status;
	private final String rejectReason;
	private final String thumbnailUrl;

	public static SellerProductResponse from(Product product) {
		return SellerProductResponse.builder()
			.id(product.getId())
			.brandId(product.getBrandId())
			.categoryId(product.getCategoryId())
			.name(product.getName())
			.price(product.getPrice())
			.description(product.getDescription())
			.stock(product.getStock())
			.soldOut(product.isSoldOut())
			.likeCount(product.getLikeCount())
			.status(product.getStatus())
			.rejectReason(product.getRejectReason())
			.thumbnailUrl(product.getThumbnailUrl())
			.build();
	}
}
