package com.kimkimkimjeonjeoni.domain.payment.enums;

public enum PaymentWebhookResult {
	APPLIED, //승인, 승인 불가로 실패/자동 취소 처리 포함
	NOTHING_TO_APPLY, //우리 결제가 아님, 결제 완료 아님, 이미 반영된 취소
	CHECK_REQUIRED //우리 API 밖에서 취소됨
}
