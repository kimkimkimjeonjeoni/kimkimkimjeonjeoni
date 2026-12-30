package com.kimkimkimjeonjeoni.common.websocket.session;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

/**
 * 웹 소켓 세션 관리
 *
 * <p> 웹 소켓 세션을 따로 보관하여 토큰 만료, 계정 상태 변경 시 연결을 끊음
 * <br> 서버 자원 낭비 및 보안 위험 해결
 */
@Component
@Slf4j
public class WebSocketSessionManager {

	// 연결을 따로 보관하여 관리
	private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

	private final ThreadPoolTaskScheduler expireScheduler = createCloseScheduler();

	public void register(WebSocketSession session) {
		sessions.put(session.getId(), session);
	}

	// 연결 끊긴 경우 따로 관리하고 있는 sessions에서도 제거
	public void unregister(String sessionId) {
		sessions.remove(sessionId);
	}

	// 연결 강제 해제 (토큰 만료 스케줄링, 계정 상태 변경 이벤트)
	public void close(String sessionId, WebSocketCloseStatus status) {
		WebSocketSession session = sessions.get(sessionId);

		if (session == null || !session.isOpen()) {
			return;
		}

		try {
			session.close(status.getStatus());
		} catch (IOException e) {
			// 별도 스레드에서 처리되므로 로깅
			log.warn("웹 소켓 세션 연결 끊기 실패. sessionId={}, cause={}", sessionId, e.getMessage());
		}
	}

	// 토큰 만료 시각 소켓 종료 스케줄링
	public void scheduleCloseOnExpiry(String sessionId, Instant expiresAt) {
		expireScheduler.schedule(() -> close(sessionId, WebSocketCloseStatus.AUTHENTICATION_FAILED), expiresAt);
	}

	private static ThreadPoolTaskScheduler createCloseScheduler() {
		ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(1);
		scheduler.setThreadNamePrefix("ws-close-");
		scheduler.initialize();
		return scheduler;
	}

	// 직접 생성하여 빈으로 관리가 안되므로 직접 정리
	@PreDestroy
	public void shutdown() {
		expireScheduler.shutdown();
	}
}
