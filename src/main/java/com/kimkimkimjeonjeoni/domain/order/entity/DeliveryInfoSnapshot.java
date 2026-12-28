package com.kimkimkimjeonjeoni.domain.order.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeliveryInfoSnapshot {

	@Column(name = "receiver_name", nullable = false, length = 50)
	private String receiverName;

	@Column(name = "receiver_phone", nullable = false, length = 13)
	private String receiverPhone;

	@Column(name = "delivery_address", nullable = false)
	private String address;

	@Column(name = "delivery_request")
	private String request;   // 배송 요청사항 (선택)

	private DeliveryInfoSnapshot(String receiverName, String receiverPhone, String address, String request) {
		this.receiverName = receiverName;
		this.receiverPhone = receiverPhone;
		this.address = address;
		this.request = request;
	}

	public static DeliveryInfoSnapshot of(String receiverName, String receiverPhone, String address, String request) {
		return new DeliveryInfoSnapshot(receiverName, receiverPhone, address, request);
	}
}
