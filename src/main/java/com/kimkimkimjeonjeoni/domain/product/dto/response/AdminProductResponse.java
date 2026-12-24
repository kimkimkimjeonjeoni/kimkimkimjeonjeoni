package com.kimkimkimjeonjeoni.domain.product.dto.response;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;

// 관리자용 응답: 심사에 필요한 등록 셀러와 승인 상태를 함께 보여준다
@Getter
@Builder(access = AccessLevel.PRIVATE)
public class AdminProductResponse {

	private final Long id;
	private final Long sellerId;
	private final Long brandId;
	private final Long categoryId;
	private final String name;
	private final long price;
	private final String description;
	private final int stock;
	private final ProductStatus status;
	private final String rejectReason;
	private final String thumbnailUrl;
	// 승인·반려를 요청할 때 그대로 돌려보낸다
	private final int contentVersion;

	public static AdminProductResponse from(Product product) {
		return AdminProductResponse.builder()
			.id(product.getId())
			.sellerId(product.getSellerId())
			.brandId(product.getBrandId())
			.categoryId(product.getCategoryId())
			.name(product.getName())
			.price(product.getPrice())
			.description(product.getDescription())
			.stock(product.getStock())
			.status(product.getStatus())
			.rejectReason(product.getRejectReason())
			.thumbnailUrl(product.getThumbnailUrl())
			.contentVersion(product.getContentVersion())
			.build();
	}
}
