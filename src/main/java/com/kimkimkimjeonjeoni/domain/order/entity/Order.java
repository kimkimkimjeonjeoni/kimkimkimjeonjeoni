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
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Table(name = "orders", indexes = {
	@Index(name = "idx_ord_customer_created", columnList = "customer_id, created_at"),
	@Index(name = "idx_ord_status_created", columnList = "status, created_at")
}, uniqueConstraints = @UniqueConstraint(
	name = "uk_ord_customer_idempotency_key", columnNames = {"customer_id", "idempotency_key"}))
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

	@Embedded
	private DeliveryInfoSnapshot deliveryInfo;

	private Long platformCustomerCouponId;

	@Column(name = "idempotency_key", nullable = false, updatable = false, length = 36)
	private String idempotencyKey;

	@Column(name = "request_hash", nullable = false, updatable = false, length = 64)
	private String requestHash;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Order(String orderNumber, String orderName, String thumbnailUrl, Long customerId,
		long totalProductAmount, long totalSellerDiscountAmount, long totalPlatformDiscountAmount,
		long deliveryFee, DeliveryInfoSnapshot deliveryInfo, Long platformCustomerCouponId,
		String idempotencyKey, String requestHash) {
		this.orderNumber = orderNumber;
		this.orderName = orderName;
		this.thumbnailUrl = thumbnailUrl;
		this.customerId = customerId;
		this.status = OrderStatus.PENDING_PAYMENT;
		this.totalProductAmount = totalProductAmount;
		this.totalSellerDiscountAmount = totalSellerDiscountAmount;
		this.totalPlatformDiscountAmount = totalPlatformDiscountAmount;
		this.deliveryFee = deliveryFee;
		this.deliveryInfo = deliveryInfo;
		this.platformCustomerCouponId = platformCustomerCouponId;
		this.idempotencyKey = idempotencyKey;
		this.requestHash = requestHash;
		validate();
	}

	public static Order create(Long customerId, DeliveryInfoSnapshot deliveryInfo, OrderCalculation calculation,
		String idempotencyKey, String requestHash) {
		return Order.builder()
			.orderNumber(NumberGenUtil.generateOrderNumber())
			.orderName(OrderNameFormatUtil.format(calculation.getProductNames()))
			.thumbnailUrl(calculation.getThumbnailUrl())
			.customerId(customerId)
			.totalProductAmount(calculation.getTotalProductAmount())
			.totalSellerDiscountAmount(calculation.getTotalSellerDiscountAmount())
			.totalPlatformDiscountAmount(calculation.getTotalPlatformDiscountAmount())
			.deliveryFee(calculation.getDeliveryFee())
			.deliveryInfo(deliveryInfo)
			.platformCustomerCouponId(calculation.getPlatformCouponId())
			.idempotencyKey(idempotencyKey)
			.requestHash(requestHash)
			.build();
	}

	public long getPaymentAmount() {
		return totalProductAmount - getTotalDiscountAmount() + deliveryFee;
	}

	public long getTotalDiscountAmount() {
		return totalSellerDiscountAmount + totalPlatformDiscountAmount;
	}

	// 같은 내용의 요청으로 만든 주문인지
	public boolean isCreatedBy(String requestHash) {
		return requestHash.equals(this.requestHash);
	}

	public boolean isPaid() {
		return status == OrderStatus.PAID;
	}

	public boolean isPendingPayment() {
		return status == OrderStatus.PENDING_PAYMENT;
	}

	// 결제 완료
	public void markPaid() {
		validateTransition(OrderStatus.PAID);
		this.status = OrderStatus.PAID;
	}

	// 주문 완료
	public void markCompleted() {
		validateTransition(OrderStatus.COMPLETED);
		this.status = OrderStatus.COMPLETED;
	}

	// 주문 취소
	public void markCancelled() {
		validateTransition(OrderStatus.CANCELLED);
		this.status = OrderStatus.CANCELLED;
	}

	// ===================================== Helper ============================================

	private void validate() {
		if (orderNumber == null || orderName == null || customerId == null || deliveryInfo == null
			|| idempotencyKey == null || requestHash == null) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER);
		}
		if (totalProductAmount < 0 || totalSellerDiscountAmount < 0 || totalPlatformDiscountAmount < 0
			|| deliveryFee < 0 || getTotalDiscountAmount() > totalProductAmount) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_AMOUNT);
		}
	}

	private void validateTransition(OrderStatus target) {
		if (!status.canTransitionTo(target)) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_STATUS);
		}
	}

}
