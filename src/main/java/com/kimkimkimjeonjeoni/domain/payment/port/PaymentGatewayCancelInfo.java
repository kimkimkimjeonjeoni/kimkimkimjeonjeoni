package com.kimkimkimjeonjeoni.domain.payment.port;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class PaymentGatewayCancelInfo {

	private static final String STATUS_SUCCEEDED = "SUCCEEDED";
	private static final String STATUS_FAILED = "FAILED";

	private final String cancellationId; // PortOne 취소 건 id (Refund 에 저장)
	private final String status; // SUCCEEDED / REQUESTED / FAILED

	public static PaymentGatewayCancelInfo of(String cancellationId, String status) {
		return new PaymentGatewayCancelInfo(cancellationId, status);
	}

	public boolean isSucceeded() {
		return STATUS_SUCCEEDED.equals(status);
	}

	public boolean isFailed() {
		return STATUS_FAILED.equals(status);
	}

	// PortOne 이 취소를 접수했는지 (취소 건 id 가 없으면 거절됐거나 결과를 알 수 없음)
	public boolean isAccepted() {
		return cancellationId != null && !isFailed();
	}
}
