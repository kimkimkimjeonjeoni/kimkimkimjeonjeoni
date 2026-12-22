package com.kimkimkimjeonjeoni.domain.product.entity;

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

@Entity
@Table(name = "product_likes", uniqueConstraints = @UniqueConstraint(name = "uk_product_like", columnNames = {
	"customer_id", "product_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductLike {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 다른 도메인(customer) → ID 참조
	@Column(nullable = false)
	private Long customerId;

	@Column(nullable = false)
	private Long productId;

	@Builder(access = AccessLevel.PRIVATE)
	private ProductLike(Long customerId, Long productId) {
		this.customerId = customerId;
		this.productId = productId;
	}

	// 한 고객은 한 상품에 한 번만 좋아요 (유니크 제약으로 보장)
	public static ProductLike create(Long customerId, Long productId) {
		return ProductLike.builder()
			.customerId(customerId)
			.productId(productId)
			.build();
	}
}
