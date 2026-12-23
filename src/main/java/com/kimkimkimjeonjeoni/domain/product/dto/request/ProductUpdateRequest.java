package com.kimkimkimjeonjeoni.domain.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 가격과 재고는 각각 별도 API(ProductPriceUpdateRequest, ProductStockUpdateRequest)로 수정한다
@Getter
@NoArgsConstructor
public class ProductUpdateRequest {

	@NotNull(message = "카테고리는 필수입니다.")
	private Long categoryId;

	@NotBlank(message = "상품명은 필수입니다.")
	@Size(max = 100, message = "상품명은 100자 이하여야 합니다.")
	private String name;

	private String description;

	@Size(max = 255, message = "썸네일 URL은 255자 이하여야 합니다.")
	private String thumbnailUrl;
}
