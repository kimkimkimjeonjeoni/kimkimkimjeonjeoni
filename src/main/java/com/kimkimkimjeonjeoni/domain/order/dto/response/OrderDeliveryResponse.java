package com.kimkimkimjeonjeoni.domain.order.dto.response;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@JsonPropertyOrder({"receiverName", "receiverPhone", "deliveryAddress", "deliveryRequest"})
public class OrderDeliveryResponse {
	private final String receiverName;
	private final String receiverPhone;
	private final String deliveryAddress;
	private final String deliveryRequest;

	// 주문 상세
	public static OrderDeliveryResponse from(DeliveryInfoSnapshot delivery) {
		return new OrderDeliveryResponse(
			delivery.getReceiverName(),
			delivery.getReceiverPhone(),
			delivery.getAddress(),
			delivery.getRequest()
		);
	}

	// 주문서 미리보기
	public static OrderDeliveryResponse from(CustomerOrderInfo customer) {
		return new OrderDeliveryResponse(
			customer.getNickname(),
			customer.getPhone(),
			customer.getAddress(),
			null
		);
	}
}
