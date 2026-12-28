package com.kimkimkimjeonjeoni.domain.cart.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "cart_items", uniqueConstraints = @UniqueConstraint(
	name = "uk_cart_items_cart_product", columnNames = {"cart_id", "product_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "cart_id", nullable = false)
	private Long cartId;

	@Column(name = "product_id", nullable = false)
	private Long productId;

	@Column(name = "quantity", nullable = false)
	private int quantity;

	// 적용한 쿠폰이 없으면 null
	@Column(name = "member_coupon_id")
	private Long memberCouponId;

	@CreationTimestamp
	@Column(name = "created_at", nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@UpdateTimestamp
	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	@Builder
	private CartItem(Long cartId, Long productId, int quantity) {
		this.cartId = cartId;
		this.productId = productId;
		this.quantity = quantity;
	}

	public static CartItem create(Long cartId, Long productId, int quantity) {
		return CartItem.builder()
			.cartId(cartId)
			.productId(productId)
			.quantity(quantity)
			.build();
	}

	public void addQuantity(int quantity) {
		this.quantity += quantity;
	}

	public void updateQuantity(int quantity) {
		this.quantity = quantity;
	}

	public void updateCoupon(Long memberCouponId) {
		this.memberCouponId = memberCouponId;
	}
}
