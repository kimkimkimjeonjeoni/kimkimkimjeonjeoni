package com.kimkimkimjeonjeoni.domain.claim.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 클레임 유형
 * - CANCEL   : 배송 준비 전(ORDERED) 취소, 환불 완료 시 바로 완료 처리
 * - RETURN   : 배송 완료(DELIVERED) 후 7일 이내 반품
 * - EXCHANGE : 배송 완료(DELIVERED) 후 7일 이내 교환
 */
@Getter
@RequiredArgsConstructor
public enum ClaimType {
	CANCEL(false),
	RETURN(true),
	EXCHANGE(true);

	private final boolean pickupRequired;
}
