package com.kimkimkimjeonjeoni.domain.payment.enums;

public enum PaymentIssueType {
	AUTO_CANCEL_FAILED, // 승인할 수 없는 결제의 자동 취소 실패
	REFUND_UNCONFIRMED // PortOne 환불 결과를 확인하지 못함
}
