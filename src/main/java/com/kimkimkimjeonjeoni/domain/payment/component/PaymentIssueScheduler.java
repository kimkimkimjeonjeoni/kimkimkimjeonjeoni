package com.kimkimkimjeonjeoni.domain.payment.component;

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

	private static final int BATCH_SIZE = 50;

	private final PaymentIssueService paymentIssueService;
	private final ClaimService claimService;
	private final ObjectMapper objectMapper;

	@Scheduled(fixedDelay = 10, timeUnit = TimeUnit.MINUTES)
	@SchedulerLock(name = "payment-issue-retry", lockAtMostFor = "10m", lockAtLeastFor = "1m")
	public void retryUnconfirmedRefunds() {
		long afterId = 0;
		while (true) {
			List<PaymentIssue> issues = paymentIssueService.findRetryableIssueList(
				PaymentIssueType.REFUND_UNCONFIRMED, afterId, BATCH_SIZE);
			if (issues.isEmpty()) {
				return;
			}
			for (PaymentIssue issue : issues) {
				afterId = issue.getId();
				if (!retry(issue)) {
					return; // PortOne 장애: 이번 실행은 멈추고 다음에 다시
				}
			}
		}
	}

	// 다음 이슈로 계속 진행해도 되면 true
	private boolean retry(PaymentIssue issue) {
		if (issue.getClaimRequest() == null) {
			return true; // 반품 완료 건: 판매자가 다시 완료하면 처리됨
		}
		try {
			claimService.replayClaim(objectMapper.readValue(issue.getClaimRequest(), ClaimReplayRequest.class));
			log.info("결과 미확인 환불 복구: issueId={}", issue.getId());
		} catch (RefundUnconfirmedException e) {
			log.warn("결과 미확인 환불 재시도도 확인 실패: issueId={}", issue.getId()); // 이슈에 이미 기록됨
		} catch (BusinessException e) {
			if (e.getErrorCode() == PaymentErrorCode.PAYMENT_GATEWAY_ERROR) {
				log.warn("PortOne 장애로 결제 이슈 재시도 중단: issueId={}", issue.getId());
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
