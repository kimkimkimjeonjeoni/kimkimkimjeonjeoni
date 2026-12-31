package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class SellerClaimItemResponse {

	private final Long orderItemId;
	private final Long productId;
	private final String productName;
	private final String thumbnailUrl;
	// 주문 수량이 아니라 클레임을 요청한 수량
	private final int quantity;

	public static SellerClaimItemResponse of(ClaimItem claimItem, OrderItem orderItem) {
		return new SellerClaimItemResponse(
			orderItem.getId(),
			orderItem.getProduct().getProductId(),
			orderItem.getProduct().getProductName(),
			orderItem.getProduct().getThumbnailUrl(),
			claimItem.getQuantity());
	}
}
