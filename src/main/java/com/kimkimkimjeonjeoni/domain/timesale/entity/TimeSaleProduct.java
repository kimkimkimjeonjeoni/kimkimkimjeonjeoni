package com.kimkimkimjeonjeoni.domain.timesale.entity;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;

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
@Table(name = "time_sale_products", uniqueConstraints = @UniqueConstraint(name = "uk_time_sale_product", columnNames = {
	"time_sale_id", "product_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TimeSaleProduct {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 같은 도메인(timesale) → LAZY 단방향
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "time_sale_id", nullable = false)
	private TimeSale timeSale;

	// 다른 도메인(product) → ID 참조
	@Column(nullable = false)
	private Long productId;

	// 한정 수량 (1 이상)
	@Column(nullable = false)
	private int limitQuantity;

	// 타임세일 가격 (0 < salePrice < 상품 가격)
	@Column(nullable = false)
	private int salePrice;

	// 판매 수량 (동시성 제어 대상)
	@Column(nullable = false)
	private int soldQuantity;

	@Builder(access = AccessLevel.PRIVATE)
	private TimeSaleProduct(TimeSale timeSale, Long productId, int limitQuantity, int salePrice,
		int soldQuantity) {
		this.timeSale = timeSale;
		this.productId = productId;
		this.limitQuantity = limitQuantity;
		this.salePrice = salePrice;
		this.soldQuantity = soldQuantity;
	}

	public static TimeSaleProduct create(TimeSale timeSale, Long productId, int limitQuantity,
		int salePrice) {
		return TimeSaleProduct.builder()
			.timeSale(timeSale)
			.productId(productId)
			.limitQuantity(limitQuantity)
			.salePrice(salePrice)
			.soldQuantity(0)
			.build();
	}

	// 판매 수량 차감 (주문 시, 동시성 제어 대상)
	public void deduct(int quantity) {
		validateQuantity(quantity);
		// soldQuantity + quantity로 비교하면 int 오버플로가 날 수 있어서 남은 수량과 비교한다
		if (quantity > limitQuantity - soldQuantity) {
			throw new BusinessException(TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
		}
		soldQuantity += quantity;
	}

	// 판매 수량 복구 (주문 취소 시)
	public void restore(int quantity) {
		validateQuantity(quantity);
		if (quantity > soldQuantity) {
			throw new BusinessException(TimeSaleErrorCode.INVALID_RESTORE_QUANTITY);
		}
		soldQuantity -= quantity;
	}

	private void validateQuantity(int quantity) {
		if (quantity < 1) {
			throw new BusinessException(TimeSaleErrorCode.INVALID_QUANTITY);
		}
	}
}
