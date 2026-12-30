package com.kimkimkimjeonjeoni.common.websocket;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.messaging.StompSubProtocolErrorHandler;

import com.kimkimkimjeonjeoni.common.websocket.security.interceptor.StompAuthInterceptor;
import com.kimkimkimjeonjeoni.common.websocket.security.interceptor.StompWhiteListInterceptor;
import com.kimkimkimjeonjeoni.common.websocket.session.WebSocketSessionManager;

import lombok.RequiredArgsConstructor;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE) // 웹 소켓을 사용하는 각 도메인들의 인가 인터셉터보다 먼저 붙음
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private final StompWhiteListInterceptor whiteListInterceptor;
	private final StompAuthInterceptor authInterceptor;
	private final WebSocketSessionManager sessionManager;
	private final StompSubProtocolErrorHandler errorHandler;

	// 메시지 브로커 설정
	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.setApplicationDestinationPrefixes("/app");
		registry.enableSimpleBroker("/topic", "/queue")
			.setHeartbeatValue(new long[] {20000, 20000})
			.setTaskScheduler(heartbeatScheduler());
		registry.setUserDestinationPrefix("/user"); // 사용자별 구독 경로 생성 (Principal 기반)

	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws"); // 프론트가 따로 없어 일단 동일 출처 허용
		registry.setErrorHandler(errorHandler);
	}

	// 인바운드 채널에 화이트리스트/인증 인터셉터 등록
	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(whiteListInterceptor, authInterceptor);
	}

	@Override
	public void configureWebSocketTransport(WebSocketTransportRegistration registry) {
		registry.addDecoratorFactory(handler -> new WebSocketHandlerDecorator(handler) {

			// 연결 생성 후 세션 따로 보관
			@Override
			public void afterConnectionEstablished(WebSocketSession session) throws Exception {
				sessionManager.register(session);
				super.afterConnectionEstablished(session);
			}

			// 연결 끊긴 후 따로 보관 중이던 세션도 제거
			@Override
			public void afterConnectionClosed(WebSocketSession session, CloseStatus closeStatus) throws Exception {
				sessionManager.unregister(session.getId());
				super.afterConnectionClosed(session, closeStatus);
			}
		});
	}

	// 로드 밸런서가 연결을 끊는 것을 방지하기 위한 하트비트 스케줄러 설정
	private ThreadPoolTaskScheduler heartbeatScheduler() {
		ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(1); // 쉬운 작업이라 1개만
		scheduler.setThreadNamePrefix("ws-heartbeat-");
		scheduler.initialize();
		return scheduler;
	}
}
