package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.messaging.simp.stomp.StompCommand;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * STOMP 허용 요청 모음 (화이트리스트)
 *
 * <p> (command, destination)로 구성. {@link StompWhiteListInterceptor}에서 사용.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public enum StompAllowedRequest {

	// 공용
	CONNECT(StompCommand.CONNECT, null),
	STOMP(StompCommand.STOMP, null),  // Connect와 같은 연결 요청
	UNSUBSCRIBE(StompCommand.UNSUBSCRIBE, null),  // 목적지가 아닌 구독id로 구독 취소
	DISCONNECT(StompCommand.DISCONNECT, null),
	SUBSCRIBE_ACK(StompCommand.SUBSCRIBE, Pattern.compile("/user/queue/ack")),

	// 문의 (추가 시 StompConversationAuthorizationInterceptor 인가 대상인지 확인)
	SUBSCRIBE_CONVERSATION(StompCommand.SUBSCRIBE, Pattern.compile("/topic/conversations/(\\d+)")),
	SEND_CONVERSATION_MESSAGE(StompCommand.SEND, Pattern.compile("/app/conversations/(\\d+)/messages"));

	private final StompCommand command;
	private final Pattern pattern;

	// 불필요한 배열 복사 방지
	private static final List<StompAllowedRequest> ALL = List.of(values());

	// 순회하며 화이트리스트에 있는지 확인
	static boolean isAllowed(StompCommand command, String destination) {
		return ALL.stream()
			.anyMatch(allowed -> allowed.matches(command, destination));
	}

	// id 경로변수 추출. matches() 호출 후에만 호출
	public Long extractPathId(String destination) {
		Matcher matcher = pattern.matcher(destination);
		if (!matcher.matches()) {
			throw new IllegalArgumentException(
				"STOMP 경로 변수 추출 실패. request=%s, destination=%s".formatted(name(), destination));  // 서버 실수. 이후 핸들러에서 로깅
		}
		return Long.valueOf(matcher.group(1));
	}

	// 삼항 연산자 가독성 떨어져서 분리
	public boolean matches(StompCommand command, String destination) {
		return matchesCommand(command) && matchesDestination(destination);
	}

	private boolean matchesCommand(StompCommand command) {
		return this.command == command;
	}

	private boolean matchesDestination(String destination) {
		if (pattern == null) {
			return true;
		}
		return destination != null && pattern.matcher(destination).matches();
	}
}