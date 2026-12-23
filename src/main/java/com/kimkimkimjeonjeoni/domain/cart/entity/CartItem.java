package com.kimkimkimjeonjeoni.domain.cart.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
	name = "cart_items",
	uniqueConstraints = {
		@UniqueConstraint(name = "uk_cart_item_cart_product", columnNames = {"cart_id", "product_id"})
	}
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "cart_id", nullable = false)
	private Cart cart;

	@Column(name = "product_id", nullable = false)
	private Long productId;

	@Column(nullable = false)
	private int quantity;

	@Builder
	private CartItem(Long productId, int quantity) {
		validateQuantity(quantity);
		this.productId = productId;
		this.quantity = quantity;
	}

	public static CartItem create(Long productId, int quantity) {
		return CartItem.builder()
			.productId(productId)
			.quantity(quantity)
			.build();
	}

	void assignCart(Cart cart) {
		this.cart = cart;
	}

	public void increaseQuantity(int amount) {
		validateQuantity(amount);
		this.quantity += amount;
	}

	public void changeQuantity(int quantity) {
		validateQuantity(quantity);
		this.quantity = quantity;
	}

	private static void validateQuantity(int quantity) {
		if (quantity <= 0) {
			throw new IllegalArgumentException("장바구니 수량은 1 이상이어야 합니다.");
		}
	}
}
