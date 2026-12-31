package com.kimkimkimjeonjeoni.domain.conversation.dto.message;

import static com.kimkimkimjeonjeoni.domain.conversation.dto.ValidationMessage.*;

import com.kimkimkimjeonjeoni.common.websocket.payload.StompRequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ConversationMessageRequest extends StompRequest {

	@NotBlank(message = CONTENT_NOT_BLANK)
	@Size(
		max = 1000,
		message = CONTENT_MAX)
	private String content;
}
