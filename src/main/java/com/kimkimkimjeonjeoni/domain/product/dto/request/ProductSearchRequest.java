package com.kimkimkimjeonjeoni.domain.product.dto.request;

import org.springframework.data.domain.Pageable;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 쿼리 파라미터로 받는 검색 조건: 검색어만 필수이고 나머지는 있을 때만 조건에 추가된다
// @ModelAttribute 는 JSON 본문과 달리 setter 로 값을 채우므로 @Setter 가 필요하다
@Getter
@Setter
@NoArgsConstructor
public class ProductSearchRequest {

	@NotBlank(message = "검색어는 필수입니다.")
	@Size(max = 100, message = "검색어는 100자 이하여야 합니다.")
	private String keyword;

	private Long categoryId;

	private Long brandId;

	@Min(value = 0, message = "최소 가격은 0원 이상이어야 합니다.")
	private Long minPrice;

	@Min(value = 0, message = "최대 가격은 0원 이상이어야 합니다.")
	private Long maxPrice;

	public boolean hasInvalidPriceRange() {
		return minPrice != null && maxPrice != null && minPrice > maxPrice;
	}

	// 결과를 바꾸는 조건을 모두 넣는다. 검색어는 사용자가 구분자(:)를 넣을 수 있어 맨 뒤에 둔다
	public String createCacheKey(Pageable pageable) {
		return "category=%s:brand=%s:min=%s:max=%s:page=%d:size=%d:sort=%s:keyword=%s".formatted(
			categoryId, brandId, minPrice, maxPrice, pageable.getPageNumber(), pageable.getPageSize(),
			pageable.getSort(), keyword.trim());
	}
}
