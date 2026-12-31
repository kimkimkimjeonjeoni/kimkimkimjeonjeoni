package com.kimkimkimjeonjeoni.domain.order.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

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
	@Index(name = "idx_oi_brand_id", columnList = "brand_id"),
	@Index(name = "idx_oi_status_delivered", columnList = "status, delivered_at")
})
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem {

	public static final int RETURN_PERIOD_DAYS = 7;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "order_id", nullable = false)
	private Long orderId;

	@Embedded
	private ProductSnapshot product;

	@Column(nullable = false)
	private int quantity;

	@Column(nullable = false)
	@Enumerated(EnumType.STRING)
	private OrderItemStatus status;

	@Column(nullable = false)
	private long sellerDiscountAmount;

	@Column(nullable = false)
	private long platformDiscountAmount;

	private Long sellerCustomerCouponId;

	private Long timeSaleProductId;

	@Column(nullable = false)
	private int refundedQuantity;

	@Column(nullable = false)
	private long refundedAmount;

	private LocalDateTime deliveredAt;
	private LocalDateTime confirmedAt;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private OrderItem(Long orderId, ProductSnapshot product, int quantity, long sellerDiscountAmount,
		long platformDiscountAmount, Long sellerCustomerCouponId, Long timeSaleProductId) {
		this.orderId = orderId;
		this.product = product;
		this.quantity = quantity;
		this.sellerDiscountAmount = sellerDiscountAmount;
		this.platformDiscountAmount = platformDiscountAmount;
		this.sellerCustomerCouponId = sellerCustomerCouponId;
		this.timeSaleProductId = timeSaleProductId;
		this.status = OrderItemStatus.ORDERED;
		this.refundedQuantity = 0;
		this.refundedAmount = 0L;
		validate();
	}

	public static OrderItem create(Long orderId, OrderItemCalculation item) {
		return OrderItem.builder()
			.orderId(orderId)
			.product(ProductSnapshot.from(item.getProduct()))
			.quantity(item.getQuantity())
			.sellerDiscountAmount(item.getSellerDiscountAmount())
			.platformDiscountAmount(item.getPlatformDiscountAmount())
			.sellerCustomerCouponId(item.getSellerCouponId())
			.timeSaleProductId(item.getTimeSaleProductId())
			.build();
	}

	public long getProductAmount() {
		return product.getUnitPrice() * quantity;
	}

	public long getDiscountAmount() {
		return sellerDiscountAmount + platformDiscountAmount;
	}

	public long getPaymentAmount() {
		return getProductAmount() - getDiscountAmount();
	}

	public int getRemainingQuantity() {
		return quantity - refundedQuantity;
	}

	public long getRefundableAmount() {
		return getPaymentAmount() - refundedAmount;
	}

	public boolean isFullyRefunded() {
		return refundedQuantity == quantity;
	}

	public boolean isCancellable() {
		return status.canTransitionTo(OrderItemStatus.CANCELLED);
	}

	public boolean isConfirmable() {
		return status.canTransitionTo(OrderItemStatus.CONFIRMED);
	}

	public boolean isAutoConfirmable(LocalDateTime deadline) {
		return isConfirmable() && deliveredAt != null && deliveredAt.isBefore(deadline);
	}

	public boolean isReturnable(LocalDateTime now) {
		return status.canTransitionTo(OrderItemStatus.RETURNED)
			&& deliveredAt != null
			&& deliveredAt.isAfter(now.minusDays(RETURN_PERIOD_DAYS));
	}

	// 주문 상품 구매 확정 (배송 완료, 이후 반품 불가)
	public void confirm(LocalDateTime now) {
		validateTransition(OrderItemStatus.CONFIRMED);
		this.status = OrderItemStatus.CONFIRMED;
		this.confirmedAt = now;
	}

	// 주문 상품 취소
	public void markCancelled() {
		validateTransition(OrderItemStatus.CANCELLED);
		this.status = OrderItemStatus.CANCELLED;
	}

	// 주문 반품 완료
	public void markReturned() {
		validateTransition(OrderItemStatus.RETURNED);
		this.status = OrderItemStatus.RETURNED;
	}

	// 배손 단계 변경 (셀러)
	public void updateShippingStatus(OrderItemStatus target, LocalDateTime now) {
		if (!target.isShippingStatus()) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_ITEM_STATUS);
		}
		validateTransition(target);
		this.status = target;
		if (target == OrderItemStatus.DELIVERED) {
			this.deliveredAt = now;
		}
	}

	// 주문 상품 부분 환불 (취소 또는 반품할 수 있는 상태에서만, 반품 기간은 클레임 신청 때 검증)
	public void refund(int quantity, long amount) {
		if (!isCancellable() && !status.canTransitionTo(OrderItemStatus.RETURNED)) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_ITEM_STATUS);
		}
		if (quantity <= 0 || amount < 0) {
			throw new BusinessException(OrderErrorCode.INVALID_REFUND);
		}

		if (quantity > getRemainingQuantity() || amount > getRefundableAmount()) {
			throw new BusinessException(OrderErrorCode.REFUND_EXCEEDS_ORDER_ITEM);
		}
		this.refundedQuantity += quantity;
		this.refundedAmount += amount;
	}

	// 수량만큼의 환불 금액 (나눠떨어지지 않는 금액은 마지막 환불에 포함)
	public long calculateRefundAmount(int quantity) {
		if (quantity == getRemainingQuantity()) {
			return getRefundableAmount();
		}
		return getPaymentAmount() * quantity / this.quantity;
	}

	// ==================================== Helper ================================================

	private void validate() {
		if (orderId == null || product == null) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER);
		}
		if (quantity <= 0) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_QUANTITY);
		}
		if (sellerDiscountAmount < 0 || platformDiscountAmount < 0 || getDiscountAmount() > getProductAmount()) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_AMOUNT);
		}
	}

	private void validateTransition(OrderItemStatus target) {
		if (!status.canTransitionTo(target)) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_ITEM_STATUS);
		}
	}
}
