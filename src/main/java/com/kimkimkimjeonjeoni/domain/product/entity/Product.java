package com.kimkimkimjeonjeoni.domain.product.entity;

import java.time.LocalDateTime;
import java.util.Objects;

import org.hibernate.annotations.DynamicUpdate;

import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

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
@Table(name = "products", indexes = {
	@Index(name = "idx_product_category_status", columnList = "category_id, status"),
	@Index(name = "idx_product_seller_id", columnList = "seller_id")
})
// 변경 감지 시 바뀐 컬럼만 UPDATE 해서, 다른 트랜잭션이 바꾼 재고·좋아요 수를 덮어쓰지 않는다
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 다른 도메인(seller, brand, category) → ID 참조
	@Column(nullable = false)
	private Long sellerId;

	@Column(nullable = false)
	private Long brandId;

	// 소분류 카테고리만 가능
	@Column(nullable = false)
	private Long categoryId;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false)
	private long price;

	@Column(columnDefinition = "TEXT")
	private String description;

	// 주문 시 차감은 조건부 UPDATE(ProductRepository.decreaseStock)로 처리한다
	@Column(nullable = false)
	private int stock;

	// 증감은 동시성 때문에 Repository 의 원자적 UPDATE 로만 처리, 엔티티 변경 감지로는 수정되지 않는다
	@Column(nullable = false, updatable = false)
	private int likeCount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ProductStatus status;

	private String rejectReason;

	private String thumbnailUrl;

	// 심사 대상인 내용(상품명, 설명, 카테고리, 이미지)이 바뀔 때마다 1씩 늘어난다
	// 관리자가 화면에서 본 내용과 승인되는 내용이 같은지 확인하는 데 쓴다. 가격·재고 변경으로는 늘어나지 않는다
	@Column(nullable = false)
	private int contentVersion;

	// 소프트 삭제
	private LocalDateTime deletedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Product(Long sellerId, Long brandId, Long categoryId, String name, long price, String description,
		int stock, int likeCount, ProductStatus status, String thumbnailUrl) {
		this.sellerId = sellerId;
		this.brandId = brandId;
		this.categoryId = categoryId;
		this.name = name;
		this.price = price;
		this.description = description;
		this.stock = stock;
		this.likeCount = likeCount;
		this.status = status;
		this.thumbnailUrl = thumbnailUrl;
	}

	// 등록 직후에는 승인 대기(PENDING)
	public static Product create(Long sellerId, Long brandId, Long categoryId, String name, long price,
		String description, int stock, String thumbnailUrl) {
		return Product.builder()
			.sellerId(sellerId)
			.brandId(brandId)
			.categoryId(categoryId)
			.name(name)
			.price(price)
			.description(description)
			.stock(stock)
			.likeCount(0)
			.status(ProductStatus.PENDING)
			.thumbnailUrl(thumbnailUrl)
			.build();
	}

	// 설명과 썸네일은 선택값이라, 요청에 없으면(null) 기존 값을 유지한다
	// 승인된 상품의 내용이 바뀌면 다시 승인을 받는다. 가격·재고는 재심사 없이 바로 반영한다
	public void update(String name, String description, Long categoryId, String thumbnailUrl) {
		String newDescription = description == null ? this.description : description;
		String newThumbnailUrl = thumbnailUrl == null ? this.thumbnailUrl : thumbnailUrl;
		boolean changed = !this.name.equals(name) || !this.categoryId.equals(categoryId)
			|| !Objects.equals(this.description, newDescription)
			|| !Objects.equals(this.thumbnailUrl, newThumbnailUrl);

		this.name = name;
		this.categoryId = categoryId;
		this.description = newDescription;
		this.thumbnailUrl = newThumbnailUrl;
		if (changed) {
			this.contentVersion++;
		}
		// 거절된 상품을 고치면 다시 승인을 요청한다. 승인된 상품은 내용이 그대로면 판매가 끊기지 않게 승인을 유지한다
		if (status == ProductStatus.REJECTED || (status == ProductStatus.APPROVED && changed)) {
			this.status = ProductStatus.PENDING;
			this.rejectReason = null;
		}
	}

	public void updatePrice(long price) {
		this.price = price;
	}

	public void updateStock(int stock) {
		this.stock = stock;
	}

	public void approve() {
		this.status = ProductStatus.APPROVED;
		this.rejectReason = null;
	}

	public void reject(String rejectReason) {
		this.status = ProductStatus.REJECTED;
		this.rejectReason = rejectReason;
	}

	public void remove() {
		this.deletedAt = LocalDateTime.now();
	}

	public boolean isOwnedBy(Long sellerId) {
		return this.sellerId.equals(sellerId);
	}

	public boolean isSoldOut() {
		return stock == 0;
	}

	public boolean isPending() {
		return status == ProductStatus.PENDING;
	}

	public boolean isDeleted() {
		return deletedAt != null;
	}
}
