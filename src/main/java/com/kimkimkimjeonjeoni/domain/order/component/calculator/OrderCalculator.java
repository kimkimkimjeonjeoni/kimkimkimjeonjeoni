package com.kimkimkimjeonjeoni.domain.order.component.calculator;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCoupons;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTarget;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderCalculator {

	private static final long FREE_DELIVERY_MIN_AMOUNT = 100_000L; // 무료 배송 기준 금액
	private static final long DELIVERY_FEE = 3_000L; // 기본 배송비

	private final OrderCouponService couponService;

	public OrderCalculation calculate(OrderTarget target, OrderCoupons coupons) {
		Long platformCouponId = coupons.getPlatformCouponId();

		// 1. 상품별 금액 + 셀러 쿠폰 할인
		List<OrderItemCalculation> items = target.getCartItems().stream()
			.map(cartItem -> calculateItem(cartItem, target.getProducts().get(cartItem.getProductId()),
				coupons.getSellerCouponId(cartItem.getCartItemId())))
			.toList();

		// 2. 플랫폼 쿠폰 할인
		long amountAfterSeller = items.stream()
			.mapToLong(OrderItemCalculation::getAmountAfterSellerDiscount).sum();
		long platformDiscount = calculateDiscount(platformCouponId, amountAfterSeller);

		// 3. 플랫폼 할인 적용
		List<OrderItemCalculation> allocatedItems = allocatePlatformDiscount(items, platformDiscount,
			amountAfterSeller);

		// 4. 배송비
		long deliveryFee = calculateDeliveryFee(amountAfterSeller - platformDiscount);

		return OrderCalculation.of(allocatedItems, platformCouponId, deliveryFee);
	}

	// ==================================== Helper =========================================

	// 상품 금액 + 셀러 쿠폰 할인 계산 (null이면 할인 없음)
	private OrderItemCalculation calculateItem(CartItemInfo cartItem, ProductOrderInfo product, Long sellerCouponId) {
		long productAmount = product.getPrice() * cartItem.getQuantity();
		long sellerDiscount = calculateDiscount(sellerCouponId, productAmount);
		return OrderItemCalculation.of(cartItem, product, sellerCouponId, sellerDiscount);
	}

	// 플랫폼 할인을 상품별
	private List<OrderItemCalculation> allocatePlatformDiscount(List<OrderItemCalculation> items, long platformDiscount,
		long amountAfterSeller) {
		if (platformDiscount == 0 || amountAfterSeller == 0) {
			return items;
		}

		List<OrderItemCalculation> result = new ArrayList<>();
		long accumulatedAmount = 0;
		long allocatedDiscount = 0;

		// 누적 금액 기준으로 안분
		for (OrderItemCalculation item : items) {
			accumulatedAmount += item.getAmountAfterSellerDiscount();
			long accumulatedDiscount = platformDiscount * accumulatedAmount / amountAfterSeller;
			result.add(item.withPlatformDiscount(accumulatedDiscount - allocatedDiscount));
			allocatedDiscount = accumulatedDiscount;
		}

		return result;
	}

	// 배송비 계산 (최종 금액에 대해서)
	private long calculateDeliveryFee(long paymentAmount) {
		return paymentAmount >= FREE_DELIVERY_MIN_AMOUNT ? 0 : DELIVERY_FEE;
	}

	// 할인 계산
	private long calculateDiscount(Long couponId, long amount) {
		if (couponId == null) {
			return 0;
		}

		// 할인 금액은 0 이상, 대상 금액 이하로 제한
		long discount = couponService.calculateDiscount(couponId, amount);
		return Math.max(0, Math.min(discount, amount));
	}
}
