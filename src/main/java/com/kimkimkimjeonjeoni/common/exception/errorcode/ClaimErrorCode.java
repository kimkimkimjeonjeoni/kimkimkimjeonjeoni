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
	ORDER_NOT_CLAIMABLE("CLAIM-006", "결제 완료된 주문만 취소 · 반품 · 교환을 요청할 수 있습니다.", 409),
	ORDER_ITEM_NOT_CLAIMABLE("CLAIM-007", "현재 상태에서는 요청할 수 없는 상품입니다.", 409),
	ACTIVE_CLAIM_EXISTS("CLAIM-008", "이미 처리 중인 클레임이 있는 상품입니다.", 409),
	CLAIM_QUANTITY_EXCEEDED("CLAIM-009", "요청 수량이 남은 수량보다 많습니다.", 400),
	DUPLICATE_CLAIM_ITEM("CLAIM-010", "같은 상품을 중복으로 요청할 수 없습니다.", 400),
	MULTIPLE_BRANDS_NOT_ALLOWED("CLAIM-011", "한 번에 한 브랜드의 상품만 요청할 수 있습니다.", 400),
	CLAIM_NOT_FOUND("CLAIM-012", "클레임을 찾을 수 없습니다.", 404),
	REJECT_REASON_REQUIRED("CLAIM-013", "거절 사유를 입력해주세요.", 400),
	EXCHANGE_REASON_NOT_ALLOWED("CLAIM-014", "교환은 상품 불량 또는 오배송인 경우에만 요청할 수 있습니다.", 400),
	IDEMPOTENCY_KEY_REUSED("CLAIM-015", "이미 다른 요청에 사용한 멱등성 키입니다. 새로운 키로 다시 요청해주세요.", 409);

	private final String code;
	private final String message;
	private final int status;
}
