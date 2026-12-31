package com.kimkimkimjeonjeoni.domain.claim.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"orderItemId", "productId", "productName", "thumbnailUrl", "quantity", "productAmount",
	"refundAmount"})
public class ClaimItemResponse {

	private final Long orderItemId;
	private final Long productId;
	private final String productName;
	private final String thumbnailUrl;
	private final int quantity;
	private final long productAmount;
	private final long refundAmount;

	public static ClaimItemResponse of(ClaimItem claimItem, OrderItem orderItem) {
		return new ClaimItemResponse(
			orderItem.getId(),
			orderItem.getProduct().getProductId(),
			orderItem.getProduct().getProductName(),
			orderItem.getProduct().getThumbnailUrl(),
			claimItem.getQuantity(),
			orderItem.getProduct().getUnitPrice() * claimItem.getQuantity(),
			claimItem.getRefundAmount());
	}
}
