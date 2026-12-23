package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BrandErrorCode implements ErrorCode {
	BRAND_NOT_FOUND("BRAND-001", "브랜드를 찾을 수 없습니다.", 404),
	DUPLICATE_BRAND_NAME("BRAND-002", "중복된 브랜드명입니다.", 409),
	BRAND_FORBIDDEN("BRAND-003", "브랜드를 삭제할 권한이 없습니다.", 403),
	BRAND_ALREADY_EXISTS("BRAND-004", "이미 브랜드를 소유하고 있습니다", 409);

	private final String code;
	private final String message;
	private final int status;
}
