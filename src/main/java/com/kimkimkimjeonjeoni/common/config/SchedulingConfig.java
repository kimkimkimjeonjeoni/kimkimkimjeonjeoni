package com.kimkimkimjeonjeoni.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// @Scheduled 작업을 켠다 (쿠폰 만료 처리 등)
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
