package com.kimkimkimjeonjeoni.domain.payment.dto.request;

import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PaymentIssueUpdateRequest {

	@NotNull(message = "변경할 상태는 필수입니다.")
	private PaymentIssueStatus status;

	@NotBlank(message = "처리 내용은 필수입니다.")
	@Size(max = 200, message = "처리 내용은 200자 이하여야 합니다.")
	private String memo;

	// PortOne 취소 내역이 우리 기록과 달라도 닫는다
	private boolean force;

	@AssertTrue(message = "RESOLVED로만 변경할 수 있습니다.")
	private boolean isResolvable() {
		return status == null || status == PaymentIssueStatus.RESOLVED;
	}
}
