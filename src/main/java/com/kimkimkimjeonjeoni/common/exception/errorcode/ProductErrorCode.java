package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProductErrorCode implements ErrorCode {

	// 다른 셀러의 상품도 존재 여부를 숨기기 위해 404로 응답한다
	PRODUCT_NOT_FOUND("PRODUCT-001", "상품을 찾을 수 없습니다.", 404),
	PRODUCT_CATEGORY_NOT_LEAF("PRODUCT-002", "상품은 소분류 카테고리에만 등록할 수 있습니다.", 400),
	SELLER_BRAND_NOT_FOUND("PRODUCT-003", "셀러의 브랜드 정보를 찾을 수 없습니다.", 404);

	private final String code;
	private final String message;
	private final int status;
}
