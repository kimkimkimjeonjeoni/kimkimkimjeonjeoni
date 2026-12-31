package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SellerErrorCode implements ErrorCode {

	SELLER_NOT_FOUND("SELLER-001", "셀러를 찾을 수 없습니다.", 404),
	SELLER_NOT_PENDING("SELLER-002", "승인 대기 중인 셀러만 승인하거나 반려할 수 있습니다.", 409),
	DUPLICATE_LOGIN_ID("SELLER-003", "이미 존재하는 아이디입니다.", 409),
	DUPLICATE_EMAIL("SELLER-004", "이미 존재하는 이메일입니다.", 409),
	DUPLICATE_BUSINESS_NUMBER("SELLER-005", "이미 등록된 사업자번호입니다.", 409),
	INACTIVE_SELLER("SELLER-006", "승인된 셀러만 이용할 수 있습니다.", 403),
	SELLER_NOT_APPROVED("SELLER-007", "승인된 셀러만 정지할 수 있습니다.", 409),
	SELLER_NOT_SUSPENDED("SELLER-008", "정지된 셀러만 정지를 해제할 수 있습니다.", 409),
	INVALID_SALES_PERIOD("SELLER-009", "조회 시작일은 종료일보다 늦을 수 없습니다.", 400),
	INVALID_RESET_TOKEN("SELLER-010", "비밀번호 재설정 토큰이 없거나 만료되었습니다.", 401);

	private final String code;
	private final String message;
	private final int status;
}
