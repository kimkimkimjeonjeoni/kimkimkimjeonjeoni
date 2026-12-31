package com.kimkimkimjeonjeoni.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

import com.kimkimkimjeonjeoni.common.websocket.redis.session.RedisSessionCloseSubscriber;
import com.kimkimkimjeonjeoni.common.websocket.redis.stomp.RedisStompSubscriber;

@Configuration
public class RedisPubSubConfig {

	@Bean
	public ChannelTopic redisStompChannel() {
		return new ChannelTopic("websocket:stomp-message");
	}

	@Bean
	public ChannelTopic redisSessionCloseChannel() {
		return new ChannelTopic("websocket:session-close");
	}

	// 채널 추가시 빈 등록

	@Bean
	public RedisMessageListenerContainer redisMessageListenerContainer(RedisConnectionFactory connectionFactory,
		RedisStompSubscriber stompSubscriber, ChannelTopic redisStompChannel,
		RedisSessionCloseSubscriber sessionCloseSubscriber, ChannelTopic redisSessionCloseChannel) {
		RedisMessageListenerContainer container = new RedisMessageListenerContainer();
		container.setConnectionFactory(connectionFactory);
		container.addMessageListener(stompSubscriber, redisStompChannel);
		container.addMessageListener(sessionCloseSubscriber, redisSessionCloseChannel);
		return container;
	}
}
