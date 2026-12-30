package com.kimkimkimjeonjeoni.domain.customer.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 주문 상품이 구매 확정될 때마다 한 줄씩 쌓는 구매 실적 내역.
@Getter
@Entity
@Table(name = "purchase_histories")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PurchaseHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// customer id 참조
	@Column(nullable = false)
	private Long customerId;

	// orderId id 참조
	@Column(nullable = false)
	private Long orderId;

	// orderItemId id 참조
	@Column(nullable = false, unique = true)
	private Long orderItemId;

	// 반영 금액 (원)
	@Column(nullable = false)
	private long amount;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Builder(access = AccessLevel.PRIVATE)
	private PurchaseHistory(Long customerId, Long orderId, Long orderItemId, long amount) {
		this.customerId = customerId;
		this.orderId = orderId;
		this.orderItemId = orderItemId;
		this.amount = amount;
	}

	public static PurchaseHistory create(Long customerId, Long orderId, Long orderItemId, long amount) {
		return PurchaseHistory.builder()
			.customerId(customerId)
			.orderId(orderId)
			.orderItemId(orderItemId)
			.amount(amount)
			.build();
	}
}
