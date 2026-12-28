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
	PRODUCT_NOT_PENDING("PRODUCT-004", "승인 대기 중인 상품만 승인하거나 반려할 수 있습니다.", 409),
	// 정렬 기준을 제한하지 않으면 없는 필드로 정렬할 때 쿼리 실행 중 예외가 나서 500이 된다
	PRODUCT_INVALID_SORT("PRODUCT-005", "지원하지 않는 정렬 기준입니다. (id, price, likeCount)", 400),
	PRODUCT_LIKE_ALREADY_EXISTS("PRODUCT-006", "이미 좋아요한 상품입니다.", 409),
	PRODUCT_LIKE_NOT_FOUND("PRODUCT-007", "좋아요하지 않은 상품입니다.", 404),
	PRODUCT_INVALID_PRICE_RANGE("PRODUCT-008", "최소 가격은 최대 가격보다 클 수 없습니다.", 400),
	// 셀러가 화면에서 본 재고와 현재 재고가 다르면, 그 사이의 주문 차감을 덮어쓰지 않도록 막는다
	PRODUCT_STOCK_CHANGED("PRODUCT-009", "그 사이 재고가 변경되었습니다. 현재 재고를 확인한 뒤 다시 수정해 주세요.", 409),
	// 관리자가 심사하는 사이 셀러가 내용을 수정하면, 확인하지 않은 내용이 승인되지 않도록 막는다
	PRODUCT_CONTENT_CHANGED("PRODUCT-010", "그 사이 상품 내용이 변경되었습니다. 변경된 내용을 확인한 뒤 다시 심사해 주세요.", 409),
	// 주문 수량이 남은 재고보다 많은 경우
	PRODUCT_OUT_OF_STOCK("PRODUCT-011", "상품의 재고가 부족합니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
