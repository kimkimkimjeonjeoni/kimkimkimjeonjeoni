package com.kimkimkimjeonjeoni.domain.conversation.dto;

public class ValidationMessage {
	public static final String SIZE_POSITIVE = "size는 양수여야 합니다.";
	public static final String SIZE_MAX = "size는 {value} 이하여야 합니다.";

	public static final String CONTENT_NOT_BLANK = "content는 필수입니다.";
	public static final String CONTENT_MAX = "content는 {max}자 이하여야 합니다.";

	static final String BEFORE_POSITIVE = "before는 양수여야 합니다.";
}
