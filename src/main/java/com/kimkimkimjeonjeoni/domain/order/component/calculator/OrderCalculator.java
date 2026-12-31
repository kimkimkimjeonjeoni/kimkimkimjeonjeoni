package com.kimkimkimjeonjeoni.domain.order.component.calculator;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCoupons;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTarget;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

@Component
public class OrderCalculator {

	private static final long FREE_DELIVERY_MIN_AMOUNT = 100_000L; // 무료 배송 기준 금액
	private static final long DELIVERY_FEE = 3_000L; // 기본 배송비

	public OrderCalculation calculate(OrderTarget target, OrderCoupons coupons) {

		// 1. 상품별 금액 + 셀러 쿠폰 할인
		List<OrderItemCalculation> items = target.getCartItems().stream()
			.map(cartItem -> calculateItem(cartItem, target.getProducts().get(cartItem.getProductId()), coupons,
				target.getTimeSaleProductId(cartItem.getProductId())))
			.toList();
		validateTotalAmount(items);

		// 2. 플랫폼 쿠폰 할인
		long amountAfterSeller = items.stream()
			.mapToLong(OrderItemCalculation::getAmountAfterSellerDiscount).sum();
		long platformDiscount = coupons.calculatePlatformDiscount(amountAfterSeller);

		// 3. 플랫폼 할인 적용
		List<OrderItemCalculation> allocatedItems = allocatePlatformDiscount(items, platformDiscount,
			amountAfterSeller);

		// 4. 배송비
		long deliveryFee = calculateDeliveryFee(amountAfterSeller - platformDiscount);

		return OrderCalculation.of(allocatedItems, coupons.getPlatformCouponId(), deliveryFee);
	}

	// ==================================== Helper =========================================

	// 상품 금액 + 셀러 쿠폰 할인 계산
	private OrderItemCalculation calculateItem(CartItemInfo cartItem, ProductOrderInfo product, OrderCoupons coupons,
		Long timeSaleProductId) {
		long productAmount = product.calculateAmount(cartItem.getQuantity());
		long sellerDiscount = coupons.calculateSellerDiscount(cartItem.getCartItemId(), productAmount);
		return OrderItemCalculation.of(cartItem, product, coupons.getSellerCouponId(cartItem.getCartItemId()),
			sellerDiscount, timeSaleProductId);
	}

	// 상품 금액 합계가 표현할 수 있는 범위인지 검증
	private void validateTotalAmount(List<OrderItemCalculation> items) {
		try {
			items.stream().mapToLong(OrderItemCalculation::getProductAmount).reduce(0, Math::addExact);
		} catch (ArithmeticException e) {
			throw new BusinessException(OrderErrorCode.INVALID_ORDER_AMOUNT);
		}
	}

	// 플랫폼 할인을 상품별
	private List<OrderItemCalculation> allocatePlatformDiscount(List<OrderItemCalculation> items, long platformDiscount,
		long amountAfterSeller) {
		if (platformDiscount == 0 || amountAfterSeller == 0) {
			return items;
		}

		BigInteger discount = BigInteger.valueOf(platformDiscount);
		BigInteger total = BigInteger.valueOf(amountAfterSeller);

		List<OrderItemCalculation> result = new ArrayList<>();
		long accumulatedAmount = 0;
		long allocatedDiscount = 0;

		// 누적 금액 기준으로 안분
		for (OrderItemCalculation item : items) {
			accumulatedAmount += item.getAmountAfterSellerDiscount();
			long accumulatedDiscount = discount.multiply(BigInteger.valueOf(accumulatedAmount))
				.divide(total)
				.longValueExact();
			result.add(item.withPlatformDiscount(accumulatedDiscount - allocatedDiscount));
			allocatedDiscount = accumulatedDiscount;
		}
		return result;
	}

	// 배송비 계산 (최종 금액에 대해서)
	private long calculateDeliveryFee(long paymentAmount) {
		return paymentAmount >= FREE_DELIVERY_MIN_AMOUNT ? 0 : DELIVERY_FEE;
	}
}
