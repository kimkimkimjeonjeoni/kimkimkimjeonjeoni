package com.kimkimkimjeonjeoni.domain.payment.facade;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.dto.request.PaymentIssueUpdateRequest;
import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGateway;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

@ExtendWith(MockitoExtension.class)
class PaymentIssueAdminFacadeTest {

	@Mock
	private PaymentIssueService paymentIssueService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private PaymentGateway paymentGateway;
	@InjectMocks
	private PaymentIssueAdminFacade paymentIssueAdminFacade;

	@Test
	@DisplayName("자동 취소 실패는 PortOne 에서 전부 취소된 뒤에 닫을 수 있다")
	void close_autoCancelFailed_onlyAfterCancelled() {
		given(paymentIssueService.findOpenIssue(1L)).willReturn(PaymentIssue.autoCancelFailed("payment-id", 1_000L,
			"사유", "key", "오류", LocalDateTime.now()));
		given(paymentGateway.findPayment("payment-id")).willReturn(payment("PAID", 0L), payment("CANCELLED", 1_000L));
		PaymentIssueUpdateRequest request = new PaymentIssueUpdateRequest();

		assertThatThrownBy(() -> paymentIssueAdminFacade.updatePaymentIssue(1L, request))
			.extracting("errorCode").isEqualTo(PaymentErrorCode.PAYMENT_ISSUE_UNSETTLED);
		then(paymentIssueService).should(never()).updateIssueResolved(anyLong(), anyLong(), any());

		paymentIssueAdminFacade.updatePaymentIssue(1L, request);
		then(paymentIssueService).should().updateIssueResolved(eq(1L), eq(0L), any());
	}

	private PaymentGatewayInfo payment(String status, long cancelledAmount) {
		return PaymentGatewayInfo.of("payment-id", status, 1_000L, cancelledAmount, "KRW", "CARD",
			LocalDateTime.now());
	}
}
