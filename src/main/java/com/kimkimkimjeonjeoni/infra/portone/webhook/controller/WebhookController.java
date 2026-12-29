package com.kimkimkimjeonjeoni.infra.portone.webhook.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.infra.portone.webhook.PortOneWebhookHandler;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/webhooks/portone")
public class WebhookController {

	private final PortOneWebhookHandler webhookHandler;

	@PostMapping
	public ResponseEntity<ApiResponse<Void>> receiveWebhook(
		@RequestBody(required = false)
		String body,
		@RequestHeader(value = "webhook-id", required = false)
		String webhookId,
		@RequestHeader(value = "webhook-timestamp", required = false)
		String webhookTimestamp,
		@RequestHeader(value = "webhook-signature", required = false)
		String webhookSignature) {
		webhookHandler.handle(body, webhookId, webhookTimestamp, webhookSignature);
		return ResponseEntity.ok(ApiResponse.ok());
	}
}
