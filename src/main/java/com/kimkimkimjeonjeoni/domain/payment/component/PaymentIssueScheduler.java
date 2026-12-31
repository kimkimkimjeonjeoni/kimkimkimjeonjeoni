package com.kimkimkimjeonjeoni.domain.payment.component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.RefundUnconfirmedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.dto.request.ClaimReplayRequest;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentIssueService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentIssueScheduler {

	private static final int MAX_CONSECUTIVE_GATEWAY_FAILURES = 5;
	private static final int BATCH_SIZE = 50;

	private final PaymentIssueService paymentIssueService;
	private final ClaimService claimService;
	private final ObjectMapper objectMapper;

	private Duration maxRunTime = Duration.ofMinutes(8); // 잠금 시간(10분)보다 짧게
	// PortOne 장애나 시간 초과로 멈춘 위치
	private volatile long resumeAfterId = 0;

	@Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
	@SchedulerLock(name = "payment-issue-retry", lockAtMostFor = "10m", lockAtLeastFor = "1m")
	public void retryUnconfirmedRefunds() {
		long startedAt = System.nanoTime();
		long afterId = resumeAfterId;
		resumeAfterId = 0; // 끝까지 처리하면 다음 주기는 처음부터
		int consecutiveFailures = 0;
		List<PaymentIssue> issues;

		do {
			issues = paymentIssueService.findRetryableIssueList(PaymentIssueType.REFUND_UNCONFIRMED, afterId,
				BATCH_SIZE);
			for (PaymentIssue issue : issues) {
				consecutiveFailures = retry(issue) ? 0 : consecutiveFailures + 1;
				afterId = issue.getId();

				if (consecutiveFailures >= MAX_CONSECUTIVE_GATEWAY_FAILURES) {
					log.warn("PortOne 실패가 {}번 이어져 이번 결제 이슈 재시도를 멈춥니다", consecutiveFailures);
					resumeAfterId = afterId;
					return;
				}
				if (System.nanoTime() - startedAt >= maxRunTime.toNanos()) {
					log.warn("결제 이슈 재시도가 {}분을 넘어 멈춥니다. 다음 주기에 이어서 처리합니다", maxRunTime.toMinutes());
					resumeAfterId = afterId;
					return;
				}
			}
		} while (issues.size() == BATCH_SIZE);
	}

	// PortOne 장애로 확인하지 못했으면 false
	private boolean retry(PaymentIssue issue) {
		if (issue.getClaimRequest() == null) {
			return true; // 반품 완료 건: 판매자가 다시 완료하면 처리됨
		}
		if (!paymentIssueService.isOpen(issue.getIdempotencyKey())) {
			return true; // 목록을 조회한 뒤 관리자가 닫음
		}
		try {
			claimService.replayClaim(objectMapper.readValue(issue.getClaimRequest(), ClaimReplayRequest.class));
			log.info("결과 미확인 환불 복구: issueId={}", issue.getId());
		} catch (RefundUnconfirmedException e) {
			log.warn("결과 미확인 환불 재시도도 확인 실패: issueId={}", issue.getId()); // 이슈에 이미 기록됨
		} catch (BusinessException e) {
			if (e.getErrorCode() == PaymentErrorCode.PAYMENT_GATEWAY_ERROR) {
				log.warn("PortOne 장애로 결제 이슈를 확인하지 못함: issueId={}", issue.getId());
				return false;
			}
			log.warn("결제 이슈 재시도 실패: issueId={}, code={}", issue.getId(), e.getErrorCode().getCode());
			paymentIssueService.recordRetryFailure(issue.getId(), e.getMessage());
		} catch (RuntimeException e) {
			log.error("결제 이슈 재시도 오류: issueId={}", issue.getId(), e);
			paymentIssueService.recordRetryFailure(issue.getId(), e.getMessage());
		}
		return true;
	}
}
