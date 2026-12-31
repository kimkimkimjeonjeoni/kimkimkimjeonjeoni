package com.kimkimkimjeonjeoni.domain.payment.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PaymentIssueCloseRequest {

	@NotBlank(message = "처리 내용은 필수입니다.")
	@Size(max = 200, message = "처리 내용은 200자 이하여야 합니다.")
	private String memo;

	// PortOne 취소 내역이 우리 기록과 달라도 닫는다 (관리자가 콘솔에서 확인한 경우)
	private boolean force;
}
