package com.kimkimkimjeonjeoni.domain.timesale.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 관리자용 타임세일 상세 (상품별 판매 수량까지)
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class TimeSaleDetailResponse {

	private final Long timeSaleId;
	private final String name;
	private final LocalDateTime startAt;
	private final LocalDateTime endAt;
	private final List<Product> products;

	public static TimeSaleDetailResponse of(TimeSale timeSale, List<TimeSaleProduct> timeSaleProducts) {
		return new TimeSaleDetailResponse(timeSale.getId(), timeSale.getName(), timeSale.getStartAt(),
			timeSale.getEndAt(), timeSaleProducts.stream().map(Product::from).toList());
	}

	@Getter
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public static class Product {

		private final Long timeSaleProductId;
		private final Long productId;
		private final int salePrice;
		private final int limitQuantity;
		private final int soldQuantity;
		private final int remainingQuantity;

		private static Product from(TimeSaleProduct timeSaleProduct) {
			return new Product(timeSaleProduct.getId(), timeSaleProduct.getProductId(),
				timeSaleProduct.getSalePrice(), timeSaleProduct.getLimitQuantity(), timeSaleProduct.getSoldQuantity(),
				timeSaleProduct.getLimitQuantity() - timeSaleProduct.getSoldQuantity());
		}
	}
}
