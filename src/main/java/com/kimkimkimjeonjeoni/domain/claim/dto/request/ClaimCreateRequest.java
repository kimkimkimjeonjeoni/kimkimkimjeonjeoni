package com.kimkimkimjeonjeoni.domain.claim.dto.request;

import java.util.Arrays;
import java.util.List;

import com.kimkimkimjeonjeoni.common.util.HashUtil;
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
	@NotNull(message = "주문 ID는 필수입니다.")
	private Long orderId;

	@NotNull(message = "클레임 유형은 필수입니다.")
	private ClaimType claimType;

	@NotNull(message = "클레임 사유는 필수입니다.")
	private ClaimReasonType claimReasonType;

	@Size(max = 500, message = "상세 사유는 500자 이하로 입력해주세요.")
	private String reason;

	@Size(max = 255, message = "수거지 주소는 255자 이하로 입력해주세요.")
	private String pickupAddress;

	@NotEmpty(message = "요청할 상품을 1개 이상 선택해주세요.")
	@Valid
	private List<@NotNull(message = "요청 상품은 null일 수 없습니다.") ClaimItemRequest> items;

	// 요청 내용의 SHA-256 해시
	public String createHash() {
		List<String> sortedItems = items.stream()
			.map(item -> item.getOrderItemId() + ":" + item.getQuantity())
			.sorted()
			.toList();
		return HashUtil.sha256(
			Arrays.asList(orderId, claimType, claimReasonType, reason, pickupAddress, sortedItems).toString());
	}
}
