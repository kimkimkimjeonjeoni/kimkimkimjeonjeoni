package com.kimkimkimjeonjeoni.infra.portone.webhook.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "webhook_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WebhookEvent {
	private static final int MAX_REASON_LENGTH = 500;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 100)
	private String webhookId;

	@Column(nullable = false, length = 100)
	private String type;

	@Column(length = 100)
	private String portonePaymentId;

	@Column(nullable = false, columnDefinition = "text")
	private String payload;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private WebhookStatus status;

	@Column(length = MAX_REASON_LENGTH)
	private String reason;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private WebhookEvent(String webhookId, String type, String portonePaymentId, String payload) {
		this.webhookId = webhookId;
		this.type = type;
		this.portonePaymentId = portonePaymentId;
		this.payload = payload;
		this.status = WebhookStatus.RECEIVED;
	}

	public static WebhookEvent create(String webhookId, String type, String portonePaymentId, String payload) {
		return WebhookEvent.builder()
			.webhookId(webhookId)
			.type(type)
			.portonePaymentId(portonePaymentId)
			.payload(payload)
			.build();
	}

	public boolean isDone() {
		return status.isDone();
	}

	public void markProcessed() {
		update(WebhookStatus.PROCESSED, null);
	}

	public void markIgnored(String reason) {
		update(WebhookStatus.IGNORED, reason);
	}

	public void markCheckRequired(String reason) {
		update(WebhookStatus.CHECK_REQUIRED, reason);
	}

	public static String truncateReason(String reason) {
		return (reason != null && reason.length() > MAX_REASON_LENGTH)
			? reason.substring(0, MAX_REASON_LENGTH) : reason;
	}

	// ============================ Helper ===============================

	private void update(WebhookStatus status, String reason) {
		this.status = status;
		this.reason = truncateReason(reason);
	}

}
