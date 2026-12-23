package com.kimkimkimjeonjeoni.domain.brand.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class BrandCreateRequest {

	@NotBlank
	@Size(max = 50, message = "브랜드명은 50자 이하입니다.")
	private String name;
}
