package com.kimkimkimjeonjeoni.domain.product.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ProductStockUpdateRequest {

	@NotNull(message = "가격은 필수입니다.")
	@Min(value = 0, message = "가격은 0원 이상이어야 합니다.")
	private Integer price;

	@NotNull(message = "재고는 필수입니다.")
	@Min(value = 0, message = "재고는 0개 이상이어야 합니다.")
	private Integer stock;
}
