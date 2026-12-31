package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class ClaimItemRequest {
	@NotNull(message = "주문 상품 ID는 필수입니다.")
	private Long orderItemId;

	@Min(value = 1, message = "수량은 1개 이상이어야 합니다.")
	private int quantity;
}
