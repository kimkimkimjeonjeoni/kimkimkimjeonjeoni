package com.kimkimkimjeonjeoni.common.exception.errorcode;

import com.kimkimkimjeonjeoni.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentErrorCode implements ErrorCode {
	INVALID_PAYMENT("PAYMENT-001", "결제 정보가 올바르지 않습니다.", 400),
	INVALID_PAYMENT_AMOUNT("PAYMENT-002", "결제 금액이 올바르지 않습니다.", 400),
	PAYMENT_NOT_FOUND("PAYMENT-003", "결제 정보를 찾을 수 없습니다.", 404),
	INVALID_PAYMENT_STATUS("PAYMENT-004", "처리할 수 없는 결제 상태입니다.", 409),
	PAYMENT_GATEWAY_ERROR("PAYMENT-005", "결제 서버와 통신에 실패했습니다. 잠시 후 다시 시도해 주세요.", 502),
	PAYMENT_NOT_PAID("PAYMENT-006", "결제가 완료되지 않았습니다.", 400),
	ORDER_EXPIRED("PAYMENT-007", "결제 가능 시간이 지난 주문입니다. 결제 금액은 자동으로 취소됩니다.", 409),
	PAYMENT_AMOUNT_MISMATCH("PAYMENT-008", "결제 금액이 주문 금액과 일치하지 않습니다. 결제 금액은 자동으로 취소됩니다.", 400),
	PAYMENT_CANCEL_FAILED("PAYMENT-009", "결제를 승인할 수 없고, 자동 취소도 확인되지 않았습니다. 고객센터로 문의해 주세요.", 502),
	PAYMENT_ALREADY_CANCELLED("PAYMENT-010", "이미 취소(환불)된 결제입니다.", 409),
	PAYMENT_PARTIALLY_CANCELLED("PAYMENT-011", "일부 취소된 결제라 승인할 수 없습니다. 남은 금액은 자동으로 취소됩니다.", 409),
	PAYMENT_CHECK_REQUIRED("PAYMENT-012", "결제 취소 결과를 확인하지 못했습니다. 고객센터로 문의해 주세요.", 502),
	INVALID_WEBHOOK("PAYMENT-013", "웹훅 서명 또는 본문이 올바르지 않습니다.", 400),
	WEBHOOK_PROCESSING_FAILED("PAYMENT-014", "웹훅 처리에 실패했습니다.", 500),
	INVALID_REFUND("PAYMENT-015", "환불 정보가 올바르지 않습니다.", 400),
	REFUND_FAILED("PAYMENT-016", "환불을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요.", 502),
	REFUND_CHECKING("PAYMENT-017", "환불 결과를 확인하고 있는 주문입니다. 확인이 끝난 뒤 다시 시도해 주세요.", 409),
	PAYMENT_ISSUE_NOT_FOUND("PAYMENT-018", "결제 이슈를 찾을 수 없습니다.", 404),
	PAYMENT_ISSUE_ALREADY_CLOSED("PAYMENT-019", "이미 닫힌 결제 이슈입니다.", 409),
	PAYMENT_ISSUE_UNSETTLED("PAYMENT-020", "PortOne 의 취소 내역이 우리 기록과 맞지 않습니다. PortOne 콘솔에서 확인해 주세요.", 409),
	PAYMENT_ISSUE_NOT_RETRYABLE("PAYMENT-021", "반품 환불은 판매자가 검수 완료를 다시 처리해야 합니다.", 409),
	PAYMENT_ISSUE_RETRY_FAILED("PAYMENT-022", "이번에도 취소 결과를 확인하지 못했습니다. PortOne 콘솔에서 확인해 주세요.", 502),
	PAYMENT_ISSUE_REFUSED("PAYMENT-023", "PortOne 이 취소를 거절했습니다. 환불되지 않았으며 이슈를 닫았습니다.", 409),
	PAYMENT_ISSUE_CHANGED("PAYMENT-024", "확인하는 동안 결제 이슈가 바뀌었습니다. 목록을 새로 고친 뒤 다시 확인해 주세요.", 409);

	private final String code;
	private final String message;
	private final int status;
}
