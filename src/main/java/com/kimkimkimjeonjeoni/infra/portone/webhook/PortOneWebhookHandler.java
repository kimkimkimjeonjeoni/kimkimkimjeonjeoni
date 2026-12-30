package com.kimkimkimjeonjeoni.infra.portone.webhook;

import java.util.Optional;
import java.util.function.Function;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentWebhookResult;
import com.kimkimkimjeonjeoni.domain.payment.facade.PaymentWebhookFacade;
import com.kimkimkimjeonjeoni.infra.portone.config.PortOneProperties;
import com.kimkimkimjeonjeoni.infra.portone.webhook.service.WebhookEventService;

import io.portone.sdk.server.webhook.Webhook;
import io.portone.sdk.server.webhook.WebhookTransaction;
import io.portone.sdk.server.webhook.WebhookTransactionCancelled;
import io.portone.sdk.server.webhook.WebhookTransactionData;
import io.portone.sdk.server.webhook.WebhookTransactionPaid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class PortOneWebhookHandler {

	private final PortOneWebhookVerifier portOneWebhookVerifier;
	private final WebhookEventService webhookEventService;
	private final PaymentWebhookFacade paymentWebhookFacade;
	private final PortOneProperties portOneProperties;

	public void handle(String body, String webhookId, String webhookTimestamp, String webhookSignature) {

		// 1. 서명 검증 + 웹훅 객체로 변환
		Webhook webhook = portOneWebhookVerifier.verify(body, webhookId, webhookTimestamp, webhookSignature);
		String type = webhook.getClass().getSimpleName();

		// 2. 이벤트 기록
		Optional<Long> received = receive(webhookId, type, findPaymentId(webhook), body);
		if (received.isEmpty()) {
			log.info("이미 처리한 웹훅: type={}, webhookId={}", type, webhookId);
			return;
		}
		Long eventId = received.get();

		// 3. 결제 반영 + 기록
		try {
			apply(eventId, webhook, type);
		} catch (RuntimeException e) {
			log.error("웹훅 처리 실패: eventId={}, type={}, webhookId={}", eventId, type, webhookId, e);
			webhookEventService.markFailed(eventId, e.getMessage());
			throw new BusinessException(PaymentErrorCode.WEBHOOK_PROCESSING_FAILED);
		}

	}

	// ======================= Helper =============================

	private Optional<Long> receive(String webhookId, String type, String paymentId, String body) {
		try {
			return webhookEventService.receive(webhookId, type, paymentId, body);
		} catch (DataIntegrityViolationException e) {
			// 같은 웹훅이 동시에 와서 먼저 저장된 경우 -> 새 트랜잭션에서 저장된 이벤트를 다시 조회한다
			return webhookEventService.receive(webhookId, type, paymentId, body);
		}
	}

	private String findPaymentId(Webhook webhook) {
		return webhook instanceof WebhookTransaction transaction ? transaction.getData().getPaymentId() : null;
	}

	private void apply(Long eventId, Webhook webhook, String type) {
		if (webhook instanceof WebhookTransactionPaid paid) {
			applyToPayment(eventId, paid.getData(), paymentWebhookFacade::handlePaid);
		} else if (webhook instanceof WebhookTransactionCancelled cancelled) {
			applyToPayment(eventId, cancelled.getData(), paymentWebhookFacade::handleCancelled);
		} else {
			// 결제 완료, 취소 외의 이벤트는 기록만
			webhookEventService.markIgnored(eventId, "처리하지 않는 이벤트: " + type);
		}
	}

	private void applyToPayment(Long eventId, WebhookTransactionData data,
		Function<String, PaymentWebhookResult> paymentHandler) {
		// 같은 PortOne 계정의 다른 상점 이벤트
		if (!portOneProperties.getStoreId().equals(data.getStoreId())) {
			webhookEventService.markIgnored(eventId, "다른 상점의 이벤트: " + data.getStoreId());
			return;
		}

		switch (paymentHandler.apply(data.getPaymentId())) {
			case APPLIED -> webhookEventService.markProcessed(eventId);
			case NOTHING_TO_APPLY -> webhookEventService.markIgnored(eventId, "결제에 반영할 내용 없음");
			case CHECK_REQUIRED -> webhookEventService.markCheckRequired(eventId, "PortOne 에서 우리 API 밖의 취소 감지");
		}
	}
}
