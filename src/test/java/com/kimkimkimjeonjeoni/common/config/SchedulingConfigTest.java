package com.kimkimkimjeonjeoni.common.config;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;

class SchedulingConfigTest {

	@Test
	@DisplayName("설정이 없으면 스케줄링이 켜진다")
	void scheduling_enabledByDefault() {
		new ApplicationContextRunner().withUserConfiguration(SchedulingConfig.class)
			.withBean(RedisConnectionFactory.class, () -> mock(RedisConnectionFactory.class)) // ShedLock 이 사용
			.run(context -> assertThat(context).hasSingleBean(ScheduledAnnotationBeanPostProcessor.class));
	}
}
