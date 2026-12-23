package com.kimkimkimjeonjeoni.domain.timesale.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TimeSaleProductCreateRequest {

	@NotNull(message = "상품 ID는 필수입니다.")
	private Long productId;

	@Min(value = 1, message = "한정 수량은 1개 이상이어야 합니다.")
	private int limitQuantity;

	@Min(value = 1, message = "타임세일 가격은 1원 이상이어야 합니다.")
	private int salePrice;
}
