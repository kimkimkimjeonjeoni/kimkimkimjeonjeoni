package com.kimkimkimjeonjeoni.domain.seller.repository.dto;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 매출 집계에 필요한 주문 상품 값만 담는다 (JPQL select new 로 만든다)
@Getter
@RequiredArgsConstructor
public class SalesOrderItem {

	private final LocalDateTime paidAt;
	private final long unitPrice;
	private final int quantity;
	private final long sellerDiscountAmount;
	private final int refundedQuantity;

	// 셀러 몫 금액: 플랫폼 쿠폰 할인은 플랫폼 부담이라 빼지 않는다
	private long getSellerAmount() {
		return unitPrice * quantity - sellerDiscountAmount;
	}

	// 매출 = 셀러 몫 금액 × (주문 수량 - 환불 수량) / 주문 수량
	public long getSalesAmount() {
		return getSellerAmount() * (quantity - refundedQuantity) / quantity;
	}

	// 환불 = 셀러 몫 금액 중 매출로 남지 않은 부분 (매출 + 환불 = 셀러 몫 금액)
	public long getRefundAmount() {
		return getSellerAmount() - getSalesAmount();
	}
}
