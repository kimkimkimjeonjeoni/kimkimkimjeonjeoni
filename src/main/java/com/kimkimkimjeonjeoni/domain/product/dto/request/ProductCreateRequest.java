package com.kimkimkimjeonjeoni.domain.product.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 셀러와 브랜드는 요청 바디가 아니라 토큰(로그인한 셀러)에서 꺼낸다
@Getter
@NoArgsConstructor
public class ProductCreateRequest {

	@NotNull(message = "카테고리는 필수입니다.")
	private Long categoryId;

	@NotBlank(message = "상품명은 필수입니다.")
	@Size(max = 100, message = "상품명은 100자 이하여야 합니다.")
	private String name;

	@NotNull(message = "가격은 필수입니다.")
	@Min(value = 0, message = "가격은 0원 이상이어야 합니다.")
	private Integer price;

	private String description;

	@NotNull(message = "재고는 필수입니다.")
	@Min(value = 0, message = "재고는 0개 이상이어야 합니다.")
	private Integer stock;

	@Size(max = 255, message = "썸네일 URL은 255자 이하여야 합니다.")
	private String thumbnailUrl;
}
