package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SellerErrorCode implements ErrorCode {

	SELLER_NOT_FOUND("SELLER-001", "셀러를 찾을 수 없습니다.", 404),
	SELLER_NOT_PENDING("SELLER-002", "승인 대기 중인 셀러만 승인하거나 반려할 수 있습니다.", 409);

	private final String code;
	private final String message;
	private final int status;
}
