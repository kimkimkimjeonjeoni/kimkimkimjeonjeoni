package com.kimkimkimjeonjeoni.common.websocket.session;

import static com.kimkimkimjeonjeoni.common.websocket.session.WebSocketCloseStatus.*;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.kimkimkimjeonjeoni.common.config.AsyncConfig;
import com.kimkimkimjeonjeoni.common.event.AdminAccessRevokedEvent;
import com.kimkimkimjeonjeoni.common.event.AdminDeactivatedEvent;
import com.kimkimkimjeonjeoni.common.websocket.redis.session.RedisSessionClosePublisher;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketUserType;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 관리자 계정 상태 변경, 접근 회수 시 이벤트 기반 세션 종료 Redis 발행
 *
 * <p> 비동기로 기존 스레드와 무관하게 처리
 * <p> 관리자만 처리 -> 고객은 본인 데이터만 전송/수신하여 보안상 큰 위협이 없으므로 따로 종료 처리하지 않음
 * <p> Redis 발행/수신 실패 시 세션 미종료는 감수 -> 토큰 만료 시각에 스케줄러로 종료 처리
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketSessionCloseEventListener {
	private final RedisSessionClosePublisher redisPublisher;

	@Async(AsyncConfig.REDIS_PUBLISH_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void publishSessionClose(AdminDeactivatedEvent event) {
		publishAdminSessionClose(event.getAdminId(), AUTHENTICATION_FAILED);
	}

	@Async(AsyncConfig.REDIS_PUBLISH_EXECUTOR)
	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	public void publishSessionClose(AdminAccessRevokedEvent event) {
		publishAdminSessionClose(event.getAdminId(), AUTHORIZATION_FAILED);
	}

	private void publishAdminSessionClose(Long adminId, WebSocketCloseStatus status) {
		try {
			redisPublisher.publish(WebSocketAuthUser.getPrincipalName(WebSocketUserType.ADMIN, adminId), status);
		} catch (Exception e) {
			log.error("세션 종료 Redis 발행 실패. adminId={} status={}", adminId, status, e);
		}
	}
}
