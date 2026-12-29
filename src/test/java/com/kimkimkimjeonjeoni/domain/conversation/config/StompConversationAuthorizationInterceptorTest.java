package com.kimkimkimjeonjeoni.domain.conversation.config;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.FieldSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ConversationErrorCode;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketAuthUser;
import com.kimkimkimjeonjeoni.common.websocket.security.WebSocketUserType;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;
import com.kimkimkimjeonjeoni.domain.conversation.repository.ConversationRepository;

@ExtendWith(MockitoExtension.class)
class StompConversationAuthorizationInterceptorTest {

	// 인증 객체 세팅
	private static final WebSocketAuthUser CUSTOMER = new WebSocketAuthUser(1L, WebSocketUserType.CUSTOMER);
	private static final WebSocketAuthUser OTHER_CUSTOMER = new WebSocketAuthUser(2L, WebSocketUserType.CUSTOMER);
	private static final WebSocketAuthUser ADMIN = new WebSocketAuthUser(1L, WebSocketUserType.ADMIN);
	private static final WebSocketAuthUser OTHER_ADMIN = new WebSocketAuthUser(2L, WebSocketUserType.ADMIN);

	private static final Long CONVERSATION_ID = 1L;

	// 인가 대상 문의 요청 목록
	private static final List<Arguments> CONVERSATION_AUTHOR_REQUESTS = List.of(
		argumentSet("채팅방 구독", StompCommand.SUBSCRIBE, "/topic/conversations/" + CONVERSATION_ID));

	@Mock
	private ConversationRepository conversationRepository;

	// 테스트 대상
	private StompConversationAuthorizationInterceptor interceptor;

	@BeforeEach
	void setUp() {
		interceptor = new StompConversationAuthorizationInterceptor(conversationRepository);
	}

	@DisplayName("문의 인가가 필요한 요청이 아닐 경우 채팅방 조회 없이 통과한다")
	@Test
	void allowNoConversationRequest() {
		Message<byte[]> message = message(StompCommand.SUBSCRIBE, "/user/queue/ack", CUSTOMER);
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
		verifyNoInteractions(conversationRepository);
	}

	@DisplayName("채팅방 전송(SEND)은 서비스에서 인가하므로 채팅방 조회 없이 통과한다")
	@Test
	void allowSendWithoutAuthorization() {
		Message<byte[]> message = message(StompCommand.SEND, "/app/conversations/" + CONVERSATION_ID + "/messages",
			OTHER_CUSTOMER);
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
		verifyNoInteractions(conversationRepository);
	}

	@DisplayName("존재하지 않는 채팅방일 경우 예외를 던진다")
	@ParameterizedTest
	@FieldSource("CONVERSATION_AUTHOR_REQUESTS")
	void throwWhenConversationNotFound(StompCommand command, String destination) {
		when(conversationRepository.findById(CONVERSATION_ID)).thenReturn(Optional.empty());
		Message<byte[]> message = message(command, destination, CUSTOMER);

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ConversationErrorCode.CONVERSATION_NOT_FOUND);
	}

	// ------------ 채팅방 참여자 ----------------

	@DisplayName("본인의 채팅방인 회원일 경우 통과한다")
	@ParameterizedTest
	@FieldSource("CONVERSATION_AUTHOR_REQUESTS")
	void allowOwner(StompCommand command, String destination) {
		givenConversation();
		Message<byte[]> message = message(command, destination, CUSTOMER);
		assertThat(interceptor.preSend(message, null)).isSameAs(message);

	}

	@DisplayName("배정된 관리자일 경우 통과한다")
	@ParameterizedTest
	@FieldSource("CONVERSATION_AUTHOR_REQUESTS")
	void allowAssignedAdmin(StompCommand command, String destination) {
		givenConversation();
		Message<byte[]> message = message(command, destination, ADMIN);
		assertThat(interceptor.preSend(message, null)).isSameAs(message);
	}

	// ------------ 채팅방 참여자 아님 ----------------

	@DisplayName("본인의 채팅방이 아닌 회원일 경우 예외를 던진다")
	@ParameterizedTest
	@FieldSource("CONVERSATION_AUTHOR_REQUESTS")
	void throwWhenNotOwner(StompCommand command, String destination) {
		givenConversation();
		Message<byte[]> message = message(command, destination, OTHER_CUSTOMER);

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
	}

	@DisplayName("할당된 관리자가 아닐 경우 예외를 던진다")
	@ParameterizedTest
	@FieldSource("CONVERSATION_AUTHOR_REQUESTS")
	void throwWhenNotAssignedAdmin(StompCommand command, String destination) {
		givenConversation();
		Message<byte[]> message = message(command, destination, OTHER_ADMIN);

		assertThatThrownBy(() -> interceptor.preSend(message, null))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(ConversationErrorCode.CONVERSATION_ACCESS_DENIED);
	}

	// 인터셉터에서 레포지토리 조회시 반환할 채팅방 설정 (CUSTOMER, ADMIN 할당된 채팅방)
	private void givenConversation() {
		Conversation conversation = Conversation.create(CUSTOMER.getId(), null, InquiryType.ETC);
		conversation.assignAdmin(ADMIN.getId());
		when(conversationRepository.findById(CONVERSATION_ID)).thenReturn(Optional.of(conversation));
	}

	// 인증 객체를 담은 메시지 생성 (사전에 인증 인터셉터 통과)
	private Message<byte[]> message(StompCommand command, String destination, WebSocketAuthUser user) {
		StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
		accessor.setDestination(destination);
		accessor.setUser(user);
		return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
	}
}
