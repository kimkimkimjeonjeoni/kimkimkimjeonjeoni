package com.kimkimkimjeonjeoni.domain.product.dto.info;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class ProductOrderInfo {
	private final Long productId;
	private final Long brandId;
	private final String brandName;
	private final String name;
	private final long price;
	private final int stock;
	private final String thumbnailUrl;

	public static ProductOrderInfo from(Product product, String brandName) {
		return new ProductOrderInfo(
			product.getId(),
			product.getBrandId(),
			brandName,
			product.getName(),
			product.getPrice(),
			product.getStock(),
			product.getThumbnailUrl());
	}

	// 수량만큼의 상품 금액
	public long calculateAmount(int quantity) {
		try {
			return Math.multiplyExact(price, quantity);
		} catch (ArithmeticException e) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_AMOUNT);
		}
	}
}
