package com.kimkimkimjeonjeoni.domain.category.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CategoryCreateRequest {

	@NotBlank(message = "카테고리 이름은 필수입니다.")
	@Size(max = 50, message = "카테고리 이름은 50자 이하여야 합니다.")
	private String name;

	// null 이면 대분류로 생성
	private Long parentId;

	@NotNull(message = "정렬 순서는 필수입니다.")
	@Min(value = 0, message = "정렬 순서는 0 이상이어야 합니다.")
	private Integer sortOrder;
}
