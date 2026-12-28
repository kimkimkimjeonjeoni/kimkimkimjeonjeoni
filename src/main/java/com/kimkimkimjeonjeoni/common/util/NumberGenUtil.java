package com.kimkimkimjeonjeoni.common.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import lombok.experimental.UtilityClass;

/**
 * 형식: {도메인}-{yyyyMMdd}-{랜덤 12자리 (숫자 + 대문자)}
 * 예시) ORD-20261220-7K3M9QX2VB4T, CLM-20261220-0D8RWN5HJ1CZ
 */
@UtilityClass
public class NumberGenUtil {

	private static final String ORDER_PREFIX = "ORD";
	private static final String PAYMENT_PREFIX = "PAY";
	private static final String CLAIM_PREFIX = "CLM";

	private static final char[] ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
	private static final int RANDOM_LENGTH = 12;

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
		StringBuilder random = new StringBuilder(RANDOM_LENGTH);
		for (int i = 0; i < RANDOM_LENGTH; i++) {
			random.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
		}
		return prefix + "-" + date + "-" + random;
	}
}
