package com.kimkimkimjeonjeoni.domain.order.entity;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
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
	private String brandName;

	@Column(nullable = false)
	private String productName;

	@Column(nullable = false)
	private long unitPrice;

	private String thumbnailUrl;

	private ProductSnapshot(Long productId, Long brandId, String brandName, String productName, long unitPrice,
		String thumbnailUrl) {
		this.productId = productId;
		this.brandId = brandId;
		this.brandName = brandName;
		this.productName = productName;
		this.unitPrice = unitPrice;
		this.thumbnailUrl = thumbnailUrl;
		validate();
	}

	public static ProductSnapshot from(ProductOrderInfo info) {
		return new ProductSnapshot(info.getProductId(), info.getBrandId(), info.getBrandName(), info.getName(),
			info.getPrice(), info.getThumbnailUrl());
	}

	// ==================================== Helper ========================================

	private void validate() {
		if (productId == null || brandId == null || productName == null || productName.isBlank()) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER);
		}
		if (unitPrice < 0) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_AMOUNT);
		}
	}
}
