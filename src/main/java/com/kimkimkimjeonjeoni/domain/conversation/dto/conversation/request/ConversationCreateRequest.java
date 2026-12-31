package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request;

import static com.kimkimkimjeonjeoni.domain.conversation.dto.ValidationMessage.*;

import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ConversationCreateRequest {

	@Positive(message = ORDER_ID_POSITIVE)
	private Long orderId; // null 가능

	@NotNull(message = INQUIRY_TYPE_NOT_NULL)
	private InquiryType inquiryType;

	@NotBlank(message = CONTENT_NOT_BLANK)
	@Size(max = 1000, message = CONTENT_MAX)
	private String content; // 첫 메시지
}
