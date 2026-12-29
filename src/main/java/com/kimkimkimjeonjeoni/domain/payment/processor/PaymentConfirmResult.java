package com.kimkimkimjeonjeoni.domain.payment.processor;

import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 결제 승인 처리 결과 (성공/실패/실패 + PortOne 취소 필요)
@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentConfirmResult {
	private final PaymentConfirmResponse response;
	private final PaymentErrorCode errorCode;
	private final long cancelAmount;
	private final String cancelReason;

	public static PaymentConfirmResult success(PaymentConfirmResponse response) {
		return new PaymentConfirmResult(response, null, 0, null);
	}

	public static PaymentConfirmResult fail(PaymentErrorCode errorCode) {
		return new PaymentConfirmResult(null, errorCode, 0, null);
	}

	public static PaymentConfirmResult cancelRequired(PaymentErrorCode errorCode, long cancelAmount,
		String cancelReason) {
		return new PaymentConfirmResult(null, errorCode, cancelAmount, cancelReason);
	}

	public boolean isSuccess() {
		return response != null;
	}

	public boolean isCancelRequired() {
		return cancelAmount > 0;
	}
}
