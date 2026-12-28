package com.kimkimkimjeonjeoni.domain.conversation.config;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ConversationErrorCode;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.common.websocket.security.interceptor.StompAllowedRequest;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;

import lombok.RequiredArgsConstructor;

/**
 * STOMP 문의 인가 인터셉터 (3)
 *
 * <p> 웹 소켓을 사용하는 도메인 중 문의에 대한 인가만을 수행
 *
 * <p> 1. WebSocketAuthUser의 type이 CUSTOMER, ADMIN 인지
 * <br> - SELLER 등은 웹 소켓을 통한 문의 기능을 이용할 수 없다
 *
 * <p> 2. 해당 채팅방에 소속된 인원인지
 * <br> - CUSTOMER: 본인의 문의 방 / ADMIN : 배정된 문의 방
 *
 * <p> 도메인 규칙이므로 도메인 패키지에 따로 배치
 * <br> common -> domain 의존성도 제거
 * <br> 종료된 방이라 메시지를 보낼 수 없다 등의 비즈니스 규칙은 서비스에서 검증
 */
@Component
@RequiredArgsConstructor
public class StompConversationAuthorizationInterceptor implements ChannelInterceptor {

	// STOMP 허용 목록 중 문의 인가에 사용되는 목록 추출
	private static final Set<StompAllowedRequest> CONVERSATION_REQUESTS = EnumSet
		.of(StompAllowedRequest.SUBSCRIBE_CONVERSATION, StompAllowedRequest.SEND_CONVERSATION_MESSAGE);

	private final ConversationRepository conversationRepository;

	@Override
	public @Nullable Message<?> preSend(Message<?> message, MessageChannel channel) {
		StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

		// NPE 방지 (현재 구조에선 없음)
		if (accessor == null) {
			return message;
		}

		Optional<StompAllowedRequest> conversationRequest = findConversationRequest(accessor);

		// 인가가 필요한 문의 요청이 아님
		if (conversationRequest.isEmpty()) {
			return message;
		}

		// 패턴과 요청으로 온 목적지를 매치하여 경로변수(id) 추출
		Long conversationId = conversationRequest.get().extractPathId(accessor.getDestination());

		// StompAuthInterceptor에서 인증 객체 존재 보장 (null 아님)
		WebSocketAuthUser user = (WebSocketAuthUser)accessor.getUser();
		authorize(conversationId, user);

		return message;
	}

	// 인가가 필요한 문의 요청 찾기 (채팅방 Sub, Send)
	private Optional<StompAllowedRequest> findConversationRequest(StompHeaderAccessor accessor) {
		return CONVERSATION_REQUESTS.stream()
			.filter(
				conversationRequest -> conversationRequest.matches(accessor.getCommand(), accessor.getDestination()))
			.findFirst();
	}

	private void authorize(Long conversationId, WebSocketAuthUser user) {
		Conversation conversation = conversationRepository.findById(conversationId)
			.orElseThrow(() -> new BusinessException(ConversationErrorCode.CONVERSATION_NOT_FOUND));

		// WebSocketAuthUser의 type 검사 및 채팅방 소속 여부를 모두 검증
		boolean isParticipant = switch (user.getType()) {
			case CUSTOMER -> conversation.isOwnedBy(user.getId());
			case ADMIN -> conversation.isAssignedTo(user.getId());
			// 웹 소켓 사용자 유형이 추가되면 컴파일 에러로 인가 규칙 정의 강제
		};

		if (!isParticipant) {
			throw new BusinessException(ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
		}
	}
}
