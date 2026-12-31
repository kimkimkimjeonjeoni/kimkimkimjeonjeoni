package com.kimkimkimjeonjeoni.domain.conversation.dto;

public class ValidationMessage {
	public static final String SIZE_POSITIVE = "size는 양수여야 합니다.";
	public static final String SIZE_MAX = "size는 {value} 이하여야 합니다.";

	public static final String PAGE_MIN = "page는 {value} 이상이어야 합니다.";

	public static final String CONTENT_NOT_BLANK = "content는 필수입니다.";
	public static final String CONTENT_MAX = "content는 {max}자 이하여야 합니다.";

	public static final String BEFORE_POSITIVE = "before는 양수여야 합니다.";

	public static final String INQUIRY_TYPE_NOT_NULL = "inquiryType은 필수입니다.";
	public static final String ORDER_ID_POSITIVE = "orderId는 양수여야 합니다.";

	public static final String LAST_READ_NOT_NULL = "lastReadMessageId는 필수입니다.";
	public static final String LAST_READ_POSITIVE = "lastReadMessageId는 양수여야 합니다.";
}
