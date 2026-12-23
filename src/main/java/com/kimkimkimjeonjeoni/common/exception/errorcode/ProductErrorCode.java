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
	// 셀러는 가입 후 브랜드를 따로 생성하므로, 브랜드 없이 상품을 등록하려는 경우가 생길 수 있다
	SELLER_BRAND_NOT_FOUND("PRODUCT-003", "등록된 브랜드가 없습니다. 브랜드를 먼저 생성해 주세요.", 404),
	// 이미 승인·반려된 상품을 다시 심사하면 상태 충돌로 본다
	PRODUCT_NOT_PENDING("PRODUCT-004", "승인 대기 중인 상품만 승인하거나 반려할 수 있습니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
