package com.kimkimkimjeonjeoni.domain.product.dto.info;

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
	private final String thumbnailUrl;
}
