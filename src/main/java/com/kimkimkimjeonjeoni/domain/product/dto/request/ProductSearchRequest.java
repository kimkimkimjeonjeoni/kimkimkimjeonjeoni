package com.kimkimkimjeonjeoni.domain.product.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 쿼리 파라미터로 받는 검색 조건: 검색어만 필수이고 나머지는 있을 때만 조건에 추가된다
@Getter
@RequiredArgsConstructor
public class ProductSearchRequest {

	@NotBlank(message = "검색어는 필수입니다.")
	@Size(max = 100, message = "검색어는 100자 이하여야 합니다.")
	private final String keyword;

	private final Long categoryId;

	private final Long brandId;

	@Min(value = 0, message = "최소 가격은 0원 이상이어야 합니다.")
	private final Integer minPrice;

	@Min(value = 0, message = "최대 가격은 0원 이상이어야 합니다.")
	private final Integer maxPrice;

	public boolean hasInvalidPriceRange() {
		return minPrice != null && maxPrice != null && minPrice > maxPrice;
	}
}
