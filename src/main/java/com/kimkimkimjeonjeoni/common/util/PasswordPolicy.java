package com.kimkimkimjeonjeoni.common.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

// 비밀번호 정책 (고객, 관리자, 셀러 공통)
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PasswordPolicy {

	public static final int MIN_LENGTH = 8;
	public static final int MAX_LENGTH = 64;
	public static final String LENGTH_MESSAGE = "비밀번호는 8자 이상 64자 이하여야 합니다.";

	public static final String PATTERN = "^(?=.*[A-Za-z])(?=.*\\d)[\\x21-\\x7E]*$";
	public static final String PATTERN_MESSAGE = "비밀번호는 영문과 숫자를 모두 포함해야 하며, 한글과 공백은 사용할 수 없습니다.";
}
