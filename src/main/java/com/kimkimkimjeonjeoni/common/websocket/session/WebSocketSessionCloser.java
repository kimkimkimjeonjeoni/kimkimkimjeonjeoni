package com.kimkimkimjeonjeoni.common.websocket.session;

import java.util.List;

import org.springframework.messaging.simp.user.SimpSession;
import org.springframework.messaging.simp.user.SimpUser;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class WebSocketSessionCloser {
	private final SimpUserRegistry userRegistry; // 사용자(Principal 이름) -> 세션 ID 목록
	private final WebSocketSessionManager sessionManager;

	public void closeLocal(String principalName, WebSocketCloseStatus closeStatus) {
		SimpUser user = userRegistry.getUser(principalName);
		if (user == null) { // 해당 서버에 연결된 세션 없음
			return;
		}

		List<SimpSession> sessions = List.copyOf(user.getSessions()); // 작업 도중 변경될 수 있어 복사본으로 진행
		sessions.forEach(session -> sessionManager.close(session.getId(), closeStatus));
	}
}
