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
	"member_id", "product_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductLike {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 다른 도메인(member) → ID 참조
	@Column(nullable = false)
	private Long memberId;

	@Column(nullable = false)
	private Long productId;

	@Builder(access = AccessLevel.PRIVATE)
	private ProductLike(Long memberId, Long productId) {
		this.memberId = memberId;
		this.productId = productId;
	}

	// 한 회원은 한 상품에 한 번만 좋아요 (유니크 제약으로 보장)
	public static ProductLike create(Long memberId, Long productId) {
		return ProductLike.builder()
			.memberId(memberId)
			.productId(productId)
			.build();
	}
}
