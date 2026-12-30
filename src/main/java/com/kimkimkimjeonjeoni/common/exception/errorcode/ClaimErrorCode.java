package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ClaimErrorCode implements ErrorCode {

	INVALID_CLAIM("CLAIM-001", "클레임 정보가 올바르지 않습니다.", 400),
	PICKUP_ADDRESS_REQUIRED("CLAIM-002", "반품 및 교환은 수거지 주소가 필요합니다.", 400),
	INVALID_CLAIM_QUANTITY("CLAIM-003", "클레임 수량은 1개 이상이어야 합니다.", 400),
	INVALID_CLAIM_STATUS("CLAIM-004", "현재 상태에서는 처리할 수 없는 클레임입니다.", 409),
	CLAIM_REASON_REQUIRED("CLAIM-005", "기타 사유를 선택한 경우 사유를 입력해주세요.", 400),
	CLAIM_NOT_FOUND("CLAIM-006", "클레임을 찾을 수 없습니다.", 404);

	private final String code;
	private final String message;
	private final int status;
}
