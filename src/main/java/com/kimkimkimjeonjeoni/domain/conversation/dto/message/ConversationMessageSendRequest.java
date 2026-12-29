package com.kimkimkimjeonjeoni.domain.conversation.dto.message;

import com.kimkimkimjeonjeoni.common.websocket.payload.StompRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ConversationMessageSendRequest extends StompRequest {

	@NotBlank(message = "content는 필수입니다.")
	@Size(
		max = 1000,
		message = "content는 1000자 이하여야 합니다.")
	private String content;
}
