package com.kimkimkimjeonjeoni.infra.portone.webhook.controller;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kimkimkimjeonjeoni.common.response.ApiResponse;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.infra.portone.dto.WebhookEventListResponse;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookStatus;
import com.kimkimkimjeonjeoni.infra.portone.webhook.service.WebhookEventService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/admin/webhook-events")
public class WebhookEventAdminController {

	private final WebhookEventService webhookEventService;

	@GetMapping
	public ResponseEntity<ApiResponse<PageResponse<WebhookEventListResponse>>> findWebhookEventList(
		@RequestParam(required = false)
		WebhookStatus status,
		@PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
		Pageable pageable) {
		return ResponseEntity.ok(ApiResponse.ok(webhookEventService.findWebhookEventList(status, pageable)));
	}
}
