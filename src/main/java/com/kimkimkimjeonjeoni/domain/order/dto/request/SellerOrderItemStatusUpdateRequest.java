package com.kimkimkimjeonjeoni.domain.order.dto.request;

import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class SellerOrderItemStatusUpdateRequest {

	@NotNull(message = "변경할 상태는 필수입니다.")
	private OrderItemStatus status;

	@AssertTrue(message = "PREPARING, DELIVERING, DELIVERED로만 변경할 수 있습니다.")
	public boolean isShippingStatus() {
		return status == null || status.isShippingStatus();
	}
}
