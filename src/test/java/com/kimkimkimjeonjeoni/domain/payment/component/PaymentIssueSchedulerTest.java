package com.kimkimkimjeonjeoni.domain.payment.component;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.LongStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.custom.RefundUnconfirmedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ClaimErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
class PaymentIssueSchedulerTest {

	private static final BusinessException GATEWAY_ERROR = new BusinessException(
		PaymentErrorCode.PAYMENT_GATEWAY_ERROR);

	@Mock
	private PaymentIssueService paymentIssueService;
	@Mock
	private ClaimService claimService;

	private PaymentIssueScheduler scheduler;

	@BeforeEach
	void setUp() {
		scheduler = new PaymentIssueScheduler(paymentIssueService, claimService, JsonMapper.builder().build());
		lenient().when(paymentIssueService.isOpen(any())).thenReturn(true);
	}

	@Test
	@DisplayName("한 이슈의 PortOne 조회가 실패해도 나머지 이슈는 계속 처리한다")
	void retry_oneGatewayError_continues() {
		givenIssues(0L, 1, 3);
		given(claimService.replayClaim(any())).willThrow(GATEWAY_ERROR).willReturn(null);

		scheduler.retryUnconfirmedRefunds();

		then(claimService).should(times(3)).replayClaim(any());
	}

	@Test
	@DisplayName("PortOne 실패가 5번 이어지면 멈추고, 다음 주기는 멈춘 곳부터 이어서 처리한다")
	void retry_consecutiveGatewayErrors_stopsAndResumes() {
		givenIssues(0L, 1, 7);
		givenIssues(5L, 6, 7);
		given(claimService.replayClaim(any()))
			.willThrow(GATEWAY_ERROR, GATEWAY_ERROR, GATEWAY_ERROR, GATEWAY_ERROR, GATEWAY_ERROR).willReturn(null);

		scheduler.retryUnconfirmedRefunds();
		then(claimService).should(times(5)).replayClaim(any());

		scheduler.retryUnconfirmedRefunds();
		then(claimService).should(times(7)).replayClaim(any());
	}

	@Test
	@DisplayName("실행 시간이 제한을 넘으면 멈추고, 다음 주기는 멈춘 곳부터 이어서 처리한다")
	void retry_overTimeLimit_stopsAndResumes() {
		ReflectionTestUtils.setField(scheduler, "maxRunTime", Duration.ZERO);
		givenIssues(0L, 1, 2);
		givenIssues(1L, 2, 2);

		scheduler.retryUnconfirmedRefunds();
		then(claimService).should(times(1)).replayClaim(any());

		scheduler.retryUnconfirmedRefunds();
		then(claimService).should(times(2)).replayClaim(any());
	}

	@Test
	@DisplayName("그 밖의 실패만 시도 횟수로 기록한다 (결과 미확인은 환불할 때 이미 기록됨)")
	void retry_recordsOtherFailuresOnly() {
		givenIssues(0L, 1, 3);
		given(claimService.replayClaim(any()))
			.willThrow(new BusinessException(ClaimErrorCode.ORDER_ITEM_NOT_CLAIMABLE))
			.willThrow(new RefundUnconfirmedException("payment-id", 1_000L, "사유", "key"))
			.willThrow(GATEWAY_ERROR);

		scheduler.retryUnconfirmedRefunds();

		then(paymentIssueService).should().recordRetryFailure(eq(1L), any());
		then(paymentIssueService).should(never()).recordRetryFailure(eq(2L), any());
		then(paymentIssueService).should(never()).recordRetryFailure(eq(3L), any());
	}

	@Test
	@DisplayName("목록을 조회한 뒤 관리자가 닫은 이슈는 다시 실행하지 않는다")
	void retry_closedAfterLoaded_skips() {
		givenIssues(0L, 1, 2);
		given(paymentIssueService.isOpen("key-1")).willReturn(false);

		scheduler.retryUnconfirmedRefunds();

		then(claimService).should(times(1)).replayClaim(any());
	}

	private void givenIssues(long afterId, long firstId, long lastId) {
		List<PaymentIssue> issues = LongStream.rangeClosed(firstId, lastId).mapToObj(this::issue).toList();
		given(paymentIssueService.findRetryableIssueList(any(), eq(afterId), anyInt())).willReturn(issues);
	}

	private PaymentIssue issue(long id) {
		PaymentIssue issue = PaymentIssue.refundUnconfirmed(1L, "payment-id", 1_000L, "사유", "key-" + id, "{}",
			"오류", LocalDateTime.now());
		ReflectionTestUtils.setField(issue, "id", id);
		return issue;
	}
}
