package com.kimkimkimjeonjeoni.infra.portone.webhook.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookEvent;
import com.kimkimkimjeonjeoni.infra.portone.webhook.entity.WebhookStatus;

public interface WebhookEventRepository extends JpaRepository<WebhookEvent, Long> {

	Optional<WebhookEvent> findByWebhookId(String webhookId);

	@Modifying
	@Query("""
			update WebhookEvent e
			set e.status = WebhookStatus.FAILED, e.reason = :reason, e.updatedAt = :now
			where e.id = :eventId and e.status in (WebhookStatus.RECEIVED, WebhookStatus.FAILED)
		""")
	int markFailedIfNotDone(
		@Param("eventId")
		Long eventId,
		@Param("reason")
		String reason,
		@Param("now")
		LocalDateTime now);

	// 확인이 필요한 이벤트 목록
	Page<WebhookEvent> findByStatusIn(Collection<WebhookStatus> statuses, Pageable pageable);
}
