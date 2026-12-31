package com.kimkimkimjeonjeoni.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.scheduling.annotation.EnableScheduling;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.redis.spring.RedisLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;

// 기본은 켜짐. 테스트에서는 연결된 DB의 데이터를 바꾸지 않도록 app.scheduling.enabled=false 로 끈다
@Configuration
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "10m")
public class SchedulingConfig {

	@Bean
	public LockProvider lockProvider(RedisConnectionFactory connectionFactory,
		@Value("${spring.profiles.active:local}")
		String environment) {
		return new RedisLockProvider(connectionFactory, environment);
	}
}
