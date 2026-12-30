package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import java.util.List;

import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ClaimCreateRequest {
	@NotNull
	private Long orderId;

	@NotNull
	private ClaimType claimType;

	@NotNull
	private ClaimReasonType claimReasonType;

	@Size(max = 500)
	private String reason;

	@Size(max = 255)
	private String pickupAddress;

	@NotEmpty
	@Valid
	private List<ClaimItemRequest> items;
}
