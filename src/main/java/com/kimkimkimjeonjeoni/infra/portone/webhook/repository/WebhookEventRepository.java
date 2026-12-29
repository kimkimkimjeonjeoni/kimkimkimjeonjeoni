package com.kimkimkimjeonjeoni.infra.portone.webhook.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookEvent;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

	Optional<WebhookEvent> findByWebhookId(String webhookId);
}
