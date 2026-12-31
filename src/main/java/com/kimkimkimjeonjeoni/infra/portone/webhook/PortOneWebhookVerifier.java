package com.kimkimkimjeonjeoni.infra.portone.webhook;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.infra.portone.config.PortOneProperties;

import io.portone.sdk.server.errors.WebhookVerificationException;
import io.portone.sdk.server.webhook.Webhook;
import io.portone.sdk.server.webhook.WebhookVerifier;

/**
 * PortOne 웹훅 서명 검증 (Standard Webhooks 규격)
 * 서명 대상: "{webhook-id}.{webhook-timestamp}.{본문}" 을 시크릿으로 HMAC-SHA256 -> Base64
 */
@Component
public class PortOneWebhookVerifier {

	private final WebhookVerifier webhookVerifier;

	public PortOneWebhookVerifier(PortOneProperties properties) {
		this.webhookVerifier = new WebhookVerifier(properties.getWebhookSecret());
	}

	// 서명/시각 검증
	public Webhook verify(String body, String webhookId, String webhookTimestamp, String webhookSignature) {
		if (body == null) {
			throw new BusinessException(PaymentErrorCode.INVALID_WEBHOOK);
		}
		try {
			return webhookVerifier.verify(body, webhookId, webhookSignature, webhookTimestamp);
		} catch (WebhookVerificationException e) {
			throw new BusinessException(PaymentErrorCode.INVALID_WEBHOOK);
		}
	}
}
