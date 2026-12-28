package com.kimkimkimjeonjeoni.common.websocket;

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
 * <p> 웹 소켓 세션을 따로 보관하여 필요시 연결 끊음
 * <br> 인증되지 않은 사용자에 대하여 연결을 끊어 서버 자원 낭비와 보안 위험을 막음
 * <br> - 인증 실패, 토큰 만료(스케줄러)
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

	// 연결 강제 해제 (인증 실패, 토큰 만료 스케줄링에 사용)
	private void close(String sessionId) {
		WebSocketSession session = sessions.get(sessionId);

		if (session == null || !session.isOpen()) {
			return;
		}

		try {
			session.close();
		} catch (IOException e) {
			// 별도 스레드에서 처리되므로 로깅
			log.warn("웹 소켓 세션 연결 끊기 실패. sessionId={}, cause={}", sessionId, e.getMessage());
		}
	}

	public void scheduleClose(String sessionId, Instant closeAt) {
		expireScheduler.schedule(() -> close(sessionId), closeAt);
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
