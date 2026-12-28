package com.kimkimkimjeonjeoni.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// 기본은 켜짐. 테스트에서는 연결된 DB의 데이터를 바꾸지 않도록 app.scheduling.enabled=false 로 끈다
@Configuration
@ConditionalOnProperty(name = "app.scheduling.enabled", havingValue = "true", matchIfMissing = true)
@EnableScheduling
public class SchedulingConfig {
}
