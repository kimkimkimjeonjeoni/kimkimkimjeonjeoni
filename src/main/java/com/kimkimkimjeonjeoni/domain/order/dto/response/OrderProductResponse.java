package com.kimkimkimjeonjeoni.domain.order.dto.response;

import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class OrderProductResponse {
	private final Long productId;
	private final Long brandId;
	private final String brandName;
	private final String productName;
	private final String thumbnailUrl;
	private final long unitPrice;

	// 주문서 미리보기
	public static OrderProductResponse from(ProductOrderInfo info) {
		return new OrderProductResponse(info.getProductId(), info.getBrandId(), info.getBrandName(),
			info.getName(), info.getThumbnailUrl(), info.getPrice());
	}

	// 주문 상세
	public static OrderProductResponse from(ProductSnapshot snapshot) {
		return new OrderProductResponse(snapshot.getProductId(), snapshot.getBrandId(), snapshot.getBrandName(),
			snapshot.getProductName(), snapshot.getThumbnailUrl(), snapshot.getUnitPrice());
	}

}
