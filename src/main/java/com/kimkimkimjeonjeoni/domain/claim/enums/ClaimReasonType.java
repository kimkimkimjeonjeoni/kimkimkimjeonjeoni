package com.kimkimkimjeonjeoni.domain.claim.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 클레임 사유 유형
 * - 구매자 귀책 (반품 배송비 구매자 부담) : CHANGE_OF_MIND, OTHER
 * - 판매자 귀책 (반품 배송비 무료)       : DEFECT, WRONG_ITEM
 */
@Getter
@RequiredArgsConstructor
public enum ClaimReasonType {
	CHANGE_OF_MIND(true, false),
	DEFECT(false, false),
	WRONG_ITEM(false, false),
	OTHER(true, true);

	private final boolean buyerFault;
	private final boolean reasonRequired;
}
