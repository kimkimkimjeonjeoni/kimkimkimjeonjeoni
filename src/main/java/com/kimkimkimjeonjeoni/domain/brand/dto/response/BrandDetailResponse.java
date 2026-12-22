package com.kimkimkimjeonjeoni.domain.brand.dto.response;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class BrandDetailResponse {

	private final Long brandId;
	private final String name;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;

	public static BrandDetailResponse from(Brand brand) {
		return new BrandDetailResponse(
			brand.getId(),
			brand.getName(),
			brand.getCreatedAt(),
			brand.getUpdatedAt());
	}
}
