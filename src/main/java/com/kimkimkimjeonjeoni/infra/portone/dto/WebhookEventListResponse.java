package com.kimkimkimjeonjeoni.infra.portone.dto;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookEvent;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookStatus;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class WebhookEventListResponse {
	private final Long id;
	private final String webhookId;
	private final String type;
	private final String portonePaymentId;
	private final WebhookStatus status;
	private final String reason;
	private final LocalDateTime createdAt;
	private final LocalDateTime updatedAt;

	public static WebhookEventListResponse from(WebhookEvent event) {
		return new WebhookEventListResponse(
			event.getId(),
			event.getWebhookId(),
			event.getType(),
			event.getPortonePaymentId(),
			event.getStatus(),
			event.getReason(),
			event.getCreatedAt(),
			event.getUpdatedAt());
	}
}
