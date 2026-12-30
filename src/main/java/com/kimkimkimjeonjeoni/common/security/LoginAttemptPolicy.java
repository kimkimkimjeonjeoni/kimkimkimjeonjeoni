package com.kimkimkimjeonjeoni.common.security;

import java.time.Duration;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum LoginAttemptPolicy {

	ADMIN(5, Duration.ofMinutes(30));

	private final int maxAttempts;
	private final Duration blockTime;


}


