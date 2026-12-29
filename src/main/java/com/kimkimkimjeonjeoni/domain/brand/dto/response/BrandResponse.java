package com.kimkimkimjeonjeoni.domain.brand.dto.response;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BrandResponse {

	private final Long brandId;
	private final String name;

	public static BrandResponse from(Brand brand) {
		return new BrandResponse(brand.getId(), brand.getName());
	}

}
