package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import java.util.List;

import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimReasonType;
import com.kimkimkimjeonjeoni.domain.claim.enums.ClaimType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ClaimEstimateRequest {

	@NotNull(message = "주문 ID는 필수입니다.")
	private Long orderId;

	@NotNull(message = "클레임 유형은 필수입니다.")
	private ClaimType claimType;

	@NotNull(message = "클레임 사유는 필수입니다.")
	private ClaimReasonType claimReasonType;

	@NotEmpty(message = "요청할 상품을 1개 이상 선택해주세요.")
	@Valid
	private List<@NotNull(message = "요청 상품은 null일 수 없습니다.") ClaimItemRequest> items;
}
