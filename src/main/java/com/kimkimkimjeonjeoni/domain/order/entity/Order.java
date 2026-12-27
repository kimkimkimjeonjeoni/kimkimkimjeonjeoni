package com.kimkimkimjeonjeoni.domain.order.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.util.NumberGenUtil;
import com.kimkimkimjeonjeoni.common.util.OrderNameFormatUtil;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;

import jakarta.persistence.Column;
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
@Table(name = "orders", indexes = {
	@Index(name = "idx_ord_customer_created", columnList = "customer_id, created_at"),
	@Index(name = "idx_ord_status_created", columnList = "status, created_at")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 30)
	private String orderNumber;

	@Column(nullable = false)
	private String orderName;

	private String thumbnailUrl;

	@Column(name = "customer_id", nullable = false)
	private Long customerId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderStatus status;

	@Column(nullable = false)
	private long totalProductAmount; // 주문 상품 금액 합계

	@Column(nullable = false)
	private long totalSellerDiscountAmount; // 셀러 쿠폰 할인

	@Column(nullable = false)
	private long totalPlatformDiscountAmount; // 플랫폼 쿠폰 할인

	@Column(nullable = false)
	private long deliveryFee;

	@Column(nullable = false)
	private String deliveryAddress;

	private Long platformCustomerCouponId;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Order(String orderNumber, String orderName, String thumbnailUrl, Long customerId,
		long totalProductAmount, long totalSellerDiscountAmount, long totalPlatformDiscountAmount,
		long deliveryFee, String deliveryAddress, Long platformCustomerCouponId) {
		this.orderNumber = orderNumber;
		this.orderName = orderName;
		this.thumbnailUrl = thumbnailUrl;
		this.customerId = customerId;
		this.status = OrderStatus.PENDING_PAYMENT;
		this.totalProductAmount = totalProductAmount;
		this.totalSellerDiscountAmount = totalSellerDiscountAmount;
		this.totalPlatformDiscountAmount = totalPlatformDiscountAmount;
		this.deliveryFee = deliveryFee;
		this.deliveryAddress = deliveryAddress;
		this.platformCustomerCouponId = platformCustomerCouponId;
		validate();
	}

	public static Order create(Long customerId, String deliveryAddress, OrderCalculation calculation) {
		return Order.builder()
			.orderNumber(NumberGenUtil.generateOrderNumber())
			.orderName(OrderNameFormatUtil.format(calculation.getProductNames()))
			.thumbnailUrl(calculation.getThumbnailUrl())
			.customerId(customerId)
			.totalProductAmount(calculation.getTotalProductAmount())
			.totalSellerDiscountAmount(calculation.getTotalSellerDiscountAmount())
			.totalPlatformDiscountAmount(calculation.getTotalPlatformDiscountAmount())
			.deliveryFee(calculation.getDeliveryFee())
			.deliveryAddress(deliveryAddress)
			.platformCustomerCouponId(calculation.getPlatformCouponId())
			.build();
	}

	public long getPaymentAmount() {
		return totalProductAmount - getTotalDiscountAmount() + deliveryFee;
	}

	public long getTotalDiscountAmount() {
		return totalSellerDiscountAmount + totalPlatformDiscountAmount;
	}

	// ===================================== Helper ============================================

	private void validate() {
		if (orderNumber == null || orderName == null || customerId == null || deliveryAddress == null) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER);
		}
		if (totalProductAmount < 0 || totalSellerDiscountAmount < 0 || totalPlatformDiscountAmount < 0
			|| deliveryFee < 0 || getTotalDiscountAmount() > totalProductAmount) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_AMOUNT);
		}
	}

}
