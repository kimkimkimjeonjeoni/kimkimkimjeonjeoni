package com.kimkimkimjeonjeoni.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import lombok.extern.slf4j.Slf4j;

/** 비동기 작업 실행기 모음 */
@EnableAsync
@Configuration
@Slf4j
public class AsyncConfig {
	public static final String REDIS_PUBLISH_EXECUTOR = "redisPublishExecutor";

	// 비동기 작업 추가 시 전용 실행기를 빈으로 등록

	@Bean(name = REDIS_PUBLISH_EXECUTOR, defaultCandidate = false) // 이름으로만 실행기 사용 가능 (기본 실행기 대체 X)
	public ThreadPoolTaskExecutor redisPublishExecutor() {
		ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
		executor.setThreadNamePrefix("redis-publish-");
		executor.setCorePoolSize(1);
		executor.setMaxPoolSize(1);
		executor.setQueueCapacity(1000); // 초과 시 로깅 후 버림
		executor.setRejectedExecutionHandler(
			(task, pool) -> log.warn("Redis 발행 대기열 초과로 작업 버림 (대기 {}건)", pool.getQueue().size()));
		return executor;
	}
}
