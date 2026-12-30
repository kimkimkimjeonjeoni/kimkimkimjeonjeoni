package com.kimkimkimjeonjeoni.infra.portone.webhook.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * 웹훅 이벤트 처리 상태
 * RECEIVED -> PROCESSED / IGNORED / CHECK_REQUIRED / FAILED
 * FAILED, RECEIVED 는 PortOne 이 다시 보내면 다시 처리
 */
public enum WebhookStatus {
	RECEIVED,
	PROCESSED,
	IGNORED,
	CHECK_REQUIRED,
	FAILED;

	// 관리자 확인 필요 상태
	public static final Set<WebhookStatus> NEEDS_ATTENTION = EnumSet.of(CHECK_REQUIRED, FAILED);

	public boolean isDone() {
		return this == PROCESSED || this == IGNORED || this == CHECK_REQUIRED;
	}
}
