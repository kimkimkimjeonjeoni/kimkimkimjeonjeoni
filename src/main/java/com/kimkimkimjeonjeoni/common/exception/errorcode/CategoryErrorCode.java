package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CategoryErrorCode implements ErrorCode {

	CATEGORY_NOT_FOUND("CATEGORY-001", "카테고리를 찾을 수 없습니다.", 404),
	CATEGORY_DEPTH_EXCEEDED("CATEGORY-002", "소분류 아래에는 카테고리를 만들 수 없습니다.", 400),
	DUPLICATE_CATEGORY_NAME("CATEGORY-003", "같은 상위 카테고리에 이미 같은 이름의 카테고리가 있습니다.", 409),
	CATEGORY_HAS_CHILDREN("CATEGORY-004", "하위 카테고리가 있는 카테고리는 삭제할 수 없습니다.", 409),
	CATEGORY_HAS_PRODUCTS("CATEGORY-005", "상품이 등록된 카테고리는 삭제할 수 없습니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
