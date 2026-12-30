package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation;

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

	@Positive(message = "orderId는 양수여야 합니다.")
	private Long orderId; // null 가능

	@NotNull(message = "inquiryType은 필수입니다.")
	private InquiryType inquiryType;

	@NotBlank(message = CONTENT_NOT_BLANK)
	@Size(max = 1000, message = CONTENT_MAX)
	private String content; // 첫 메시지
}
