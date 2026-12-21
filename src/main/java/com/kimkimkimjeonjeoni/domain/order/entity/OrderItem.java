package com.kimkimkimjeonjeoni.domain.order.entity;

import java.time.LocalDateTime;

import com.kimkimkimjeonjeoni.common.entity.BaseEntity;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "order_items", indexes = {
	@Index(name = "idx_oi_order_id", columnList = "order_id"),
	@Index(name = "idx_oi_brand_id", columnList = "brand_id")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseEntity {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long orderId;

	@Embedded
	private ProductSnapshot product;

	@Column(nullable = false)
	private int quantity;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private OrderItemStatus status;

	@Column(nullable = false)
	private long discountAmount;

	private Long marketCouponId;

	private LocalDateTime deliveredAt;
	private LocalDateTime confirmedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private OrderItem(Long orderId, ProductSnapshot product, int quantity, long discountAmount, Long marketCouponId) {
		this.orderId = orderId;
		this.product = product;
		this.quantity = quantity;
		this.discountAmount = discountAmount;
		this.marketCouponId = marketCouponId;
		this.status = OrderItemStatus.ORDERED;
		validate();
	}

	public static OrderItem create(Long orderId, ProductOrderInfo info, int quantity, Long marketCouponId,
		long discountAmount) {

		return OrderItem.builder()
			.orderId(orderId)
			.product(ProductSnapshot.from(info))
			.quantity(quantity)
			.discountAmount(discountAmount)
			.marketCouponId(marketCouponId)
			.build();
	}

	// ==================================== Helper ================================================

	private void validate() {
		if (quantity <= 0) {
			// throw new BusinessException(ErrorCode.INVALID_ORDER_QUANTITY);
		}
		if (discountAmount < 0 || discountAmount > getProductAmount()) {
			// throw new BusinessException(ErrorCode.INVALID_ORDER_AMOUNT);
		}
	}

	public long getProductAmount() {
		return product.getUnitPrice() * quantity;
	}

	public long getFinalPrice() {
		return getProductAmount() - discountAmount;
	}
}
