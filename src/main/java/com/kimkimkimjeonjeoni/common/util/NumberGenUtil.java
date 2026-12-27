package com.kimkimkimjeonjeoni.common.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import lombok.experimental.UtilityClass;

/**
 * 형식: {도메인}-{yyyyMMdd}-{랜덤 10자리}
 * 예시) ORD-20261220-4829103756, CLM-20261220-0193847562
 */
@UtilityClass
public class NumberGenUtil {

	private static final String ORDER_PREFIX = "ORD";
	private static final String PAYMENT_PREFIX = "PAY";
	private static final String CLAIM_PREFIX = "CLM";

	private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
	private static final SecureRandom RANDOM = new SecureRandom();

	// 주문번호
	public String generateOrderNumber() {
		return generate(ORDER_PREFIX);
	}

	// PortOne 결제 ID
	public String generatePortonePaymentId() {
		return generate(PAYMENT_PREFIX);
	}

	// 클레임 번호
	public String generateClaimNumber() {
		return generate(CLAIM_PREFIX);
	}

	private String generate(String prefix) {
		String date = LocalDate.now().format(DATE_FORMAT);
		long random = RANDOM.nextLong(10_000_000_000L);
		return prefix + "-" + date + "-" + String.format("%010d", random);
	}
}
