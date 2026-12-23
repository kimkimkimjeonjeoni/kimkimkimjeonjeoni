package com.kimkimkimjeonjeoni.domain.product.entity;

import java.time.LocalDateTime;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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

// 상품 심사 이력: 반려 → 셀러 수정 → 재심사가 반복될 수 있어서 상품에 덮어쓰지 않고 심사할 때마다 한 줄씩 쌓는다
@Entity
@Table(name = "product_review_histories", indexes = {
	@Index(name = "idx_product_review_history_product_id", columnList = "product_id")})
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductReviewHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long productId;

	// 심사한 관리자 (다른 도메인 → ID 참조)
	@Column(nullable = false)
	private Long adminId;

	// 심사 결과: APPROVED 또는 REJECTED
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ProductStatus result;

	// 반려일 때만 값이 있다
	private String rejectReason;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private LocalDateTime reviewedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private ProductReviewHistory(Long productId, Long adminId, ProductStatus result, String rejectReason) {
		this.productId = productId;
		this.adminId = adminId;
		this.result = result;
		this.rejectReason = rejectReason;
	}

	public static ProductReviewHistory approved(Long productId, Long adminId) {
		return ProductReviewHistory.builder()
			.productId(productId)
			.adminId(adminId)
			.result(ProductStatus.APPROVED)
			.build();
	}

	public static ProductReviewHistory rejected(Long productId, Long adminId, String rejectReason) {
		return ProductReviewHistory.builder()
			.productId(productId)
			.adminId(adminId)
			.result(ProductStatus.REJECTED)
			.rejectReason(rejectReason)
			.build();
	}
}
