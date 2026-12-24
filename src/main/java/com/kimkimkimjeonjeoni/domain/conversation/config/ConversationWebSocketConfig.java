package com.kimkimkimjeonjeoni.domain.conversation.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

import lombok.RequiredArgsConstructor;

/**
 * 문의 인가 인터셉터 등록
 *
 * <p> 문의에 한정된 설정이고 common패키지에 위치시킬 경우 common->domain 의존이 생기므로 domain 패키지로 분리
 */
@Configuration
@RequiredArgsConstructor
public class ConversationWebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final StompConversationAuthorizationInterceptor conversationInterceptor;

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(conversationInterceptor);
	}
}
