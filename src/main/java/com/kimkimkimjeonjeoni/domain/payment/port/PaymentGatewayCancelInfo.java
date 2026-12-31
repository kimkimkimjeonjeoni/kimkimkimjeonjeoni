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

	// 앞선 취소가 PortOne 에서 확인됨
	public static PaymentGatewayCancelInfo succeeded(String cancellationId) {
		return new PaymentGatewayCancelInfo(cancellationId, STATUS_SUCCEEDED);
	}

	// 결과를 알 수 없음 (사람이 확인)
	public static PaymentGatewayCancelInfo unknown() {
		return new PaymentGatewayCancelInfo(null, null);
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
