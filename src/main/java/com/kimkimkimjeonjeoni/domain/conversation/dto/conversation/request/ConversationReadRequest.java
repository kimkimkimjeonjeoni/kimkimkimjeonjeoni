package com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request;

import static com.kimkimkimjeonjeoni.domain.conversation.dto.ValidationMessage.*;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ConversationReadRequest {

	@NotNull(message = LAST_READ_NOT_NULL)
	@Positive(message = LAST_READ_POSITIVE)
	private Long lastReadMessageId;
}
