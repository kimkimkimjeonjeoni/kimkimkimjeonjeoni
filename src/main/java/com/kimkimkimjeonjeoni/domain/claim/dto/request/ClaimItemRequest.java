package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ClaimItemRequest {
	@NotNull
	private Long orderItemId;

	@Min(1)
	private int quantity;
}
