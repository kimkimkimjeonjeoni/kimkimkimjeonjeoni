package com.kimkimkimjeonjeoni.common.websocket.security.interceptor;

import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;
import org.springframework.messaging.simp.stomp.StompCommand;

/**
 * StompAllowedRequest 허용 요청 목록 검사 및 판단 테스트
 *
 * <p> {@link StompAllowedRequest}에 정의된 허용 요청 목록이 실제와 맞는지와 올바르게 판단되는지 테스트합니다.
 */
class StompAllowedRequestTest {

	// 실제 허용 목록 규칙. 규칙 추가 시 반영 필수
	private static final List<Arguments> ALLOWED_REQUESTS = List.of(
		Arguments.of(StompCommand.CONNECT, null),
		Arguments.of(StompCommand.STOMP, null),
		Arguments.of(StompCommand.UNSUBSCRIBE, null),
		Arguments.of(StompCommand.DISCONNECT, null),
		Arguments.of(StompCommand.SUBSCRIBE, "/user/queue/ack"),
		Arguments.of(StompCommand.SUBSCRIBE, "/topic/conversations/1"),
		Arguments.of(StompCommand.SEND, "/app/conversations/1/messages"));

	// 각 예외 상황에 따른 거부 사례.
	private static final List<Arguments> REJECTED_REQUESTS = List.of(
		Arguments.of(StompCommand.BEGIN, null), // 사용하지 않는 command
		Arguments.of(StompCommand.SUBSCRIBE, null), // destination 필수인데 없는 경우
		Arguments.of(StompCommand.SUBSCRIBE, "/topic/conversations/1/a"), // destination 형식이 다른 경우
		Arguments.of(StompCommand.SUBSCRIBE, "/topic/conversations/a"), // id 경로변수가 숫자로 안 들어올 경우
		Arguments.of(StompCommand.SEND, "/topic/conversation/1") // command와 destination의 매핑이 다른 경우 (구독 경로로 send 상황)
	);

	@DisplayName("테스트와 StompAllowedRequest의 허용 목록 개수가 동일하다 (테스트 누락 방지)")
	@Test
	void sameCount() {
		assertThat(ALLOWED_REQUESTS).hasSize(StompAllowedRequest.values().length);
	}

	@DisplayName("허용 목록에 있는 요청은 허용한다")
	@ParameterizedTest(name = "{0} {1}")
	@FieldSource("ALLOWED_REQUESTS")
	void allowListRequest(StompCommand command, String destination) {
		assertThat(StompAllowedRequest.isAllowed(command, destination)).isTrue();
	}

	@DisplayName("허용 목록에 없는 요청은 거부한다")
	@ParameterizedTest(name = "{0} {1}")
	@FieldSource("REJECTED_REQUESTS")
	void rejectListRequest(StompCommand command, String destination) {
		assertThat(StompAllowedRequest.isAllowed(command, destination)).isFalse();
	}

	@DisplayName("ID 경로변수를 정상적으로 추출할 수 있다")
	@Test
	void extractPathId() {
		assertThat(StompAllowedRequest.SUBSCRIBE_CONVERSATION.extractPathId("/topic/conversations/1"))
			.isEqualTo(1L);
	}
	
	@DisplayName("ID 경로변수 추출시 패턴과 맞지않는 destination이면 예외를 던진다")
	@Test
	void throwWhenDestinationNotMatched() {
		assertThatThrownBy(() -> StompAllowedRequest.SUBSCRIBE_CONVERSATION
			.extractPathId("/topic/other")).isInstanceOf(IllegalArgumentException.class);
	}
}
