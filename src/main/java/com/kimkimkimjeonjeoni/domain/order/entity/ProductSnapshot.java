package com.kimkimkimjeonjeoni.domain.order.entity;

import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductSnapshot {

	@Column(nullable = false)
	private Long productId;

	@Column(nullable = false)
	private Long brandId;

	@Column(nullable = false)
	private String productName;

	@Column(nullable = false)
	private long unitPrice;

	private ProductSnapshot(Long productId, Long brandId, String productName, long unitPrice) {
		this.productId = productId;
		this.brandId = brandId;
		this.productName = productName;
		this.unitPrice = unitPrice;
	}

	public static ProductSnapshot from(ProductOrderInfo info) {
		return new ProductSnapshot(info.getProductId(), info.getBrandId(), info.getName(), info.getPrice());
	}

}
