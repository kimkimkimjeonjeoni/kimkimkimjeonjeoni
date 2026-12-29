package com.kimkimkimjeonjeoni.infra.portone.webhook.service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.infra.portone.dto.WebhookEventListResponse;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookEvent;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookStatus;
import com.kimkimkimjeonjeoni.infra.portone.webhook.repository.WebhookEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * 웹훅 이벤트 기록
 * 각 메서드는 자기 트랜잭션에서 바로 커밋
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WebhookEventService {

	private final WebhookEventRepository webhookEventRepository;

	// 기능 : 이벤트 저장
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public Optional<Long> receive(String webhookId, String type, String portonePaymentId, String payload) {
		Optional<WebhookEvent> existing = webhookEventRepository.findByWebhookId(webhookId);
		if (existing.isPresent()) {
			WebhookEvent event = existing.get();
			return event.isDone() ? Optional.empty() : Optional.of(event.getId());
		}

		WebhookEvent saved = webhookEventRepository.saveAndFlush(
			WebhookEvent.create(webhookId, type, portonePaymentId, payload));
		return Optional.of(saved.getId());
	}

	// 기능 : 확인 필요한 이벤트 조회 (관리자)
	public PageResponse<WebhookEventListResponse> findWebhookEventList(WebhookStatus status, Pageable pageable) {
		Set<WebhookStatus> statuses = (status == null) ? WebhookStatus.NEEDS_ATTENTION : Set.of(status);
		return PageResponse.from(webhookEventRepository.findByStatusIn(statuses, pageable),
			WebhookEventListResponse::from);
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void markProcessed(Long eventId) {
		findEvent(eventId).markProcessed();
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void markIgnored(Long eventId, String reason) {
		findEvent(eventId).markIgnored(reason);
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void markCheckRequired(Long eventId, String reason) {
		findEvent(eventId).markCheckRequired(reason);
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void markFailed(Long eventId, String reason) {
		webhookEventRepository.markFailedIfNotDone(eventId, WebhookEvent.truncateReason(reason), LocalDateTime.now());
	}

	private WebhookEvent findEvent(Long eventId) {
		return webhookEventRepository.findById(eventId).orElseThrow(
			() -> new IllegalStateException("웹훅 이벤트가 없습니다. eventId=" + eventId));
	}
}
