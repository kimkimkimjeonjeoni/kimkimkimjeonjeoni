package com.kimkimkimjeonjeoni.domain.order.component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.domain.coupon.dto.info.CouponOrderInfo;
import com.kimkimkimjeonjeoni.domain.coupon.dto.response.OrderCouponOptionResponse;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderCouponOptionLoader {

	private static final String MIN_ORDER_AMOUNT_NOT_MET = "최소 주문 금액 미달";
	private static final String PLATFORM_MIN_ORDER_AMOUNT_NOT_MET = "플랫폼 쿠폰 최소 금액 미달";
	private static final String USED_ON_OTHER_ITEM = "다른 상품에 적용 중";
	private static final String NOT_STACKABLE = "다른 쿠폰과 함께 쓸 수 없음";

	private final OrderCouponService orderCouponService;

	public OrderCouponOptions load(Long customerId, OrderCalculation calculation) {

		// 1. 사용 가능 쿠폰
		Map<Long, CouponOrderInfo> coupons = orderCouponService.findUsableCouponOrderInfoList(customerId).stream()
			.collect(Collectors.toMap(CouponOrderInfo::getCustomerCouponId, Function.identity(),
				(a, b) -> a, LinkedHashMap::new));

		// 2. 적용된 셀러 쿠폰 : Map<장바구니 상품 ID, 회원 쿠폰 ID>
		Map<Long, Long> appliedSellerCouponIds = new HashMap<>();
		for (OrderItemCalculation item : calculation.getItems()) {
			if (item.getSellerCouponId() != null) {
				appliedSellerCouponIds.put(item.getCartItem().getCartItemId(), item.getSellerCouponId());
			}
		}

		// 3. 셀러 쿠폰 할인 후 금액 (플랫폼 쿠폰의 최소 주문 금액 기준, 계산기와 같음)
		long amountAfterSeller = calculation.getItems().stream()
			.mapToLong(OrderItemCalculation::getAmountAfterSellerDiscount).sum();

		// 4. 상품별 셀러 쿠폰 선택지
		Map<Long, List<OrderCouponOptionResponse>> sellerOptions = new HashMap<>();
		for (OrderItemCalculation item : calculation.getItems()) {
			Long cartItemId = item.getCartItem().getCartItemId();
			List<OrderCouponOptionResponse> options = coupons.values().stream()
				.filter(coupon -> coupon.isSellerCouponOf(item.getProduct().getBrandId()))
				.map(coupon -> sellerOption(coupon, item, amountAfterSeller - item.getAmountAfterSellerDiscount(),
					appliedSellerCouponIds, calculation.getPlatformCouponId(), coupons))
				.sorted(BY_USABLE_THEN_DISCOUNT)
				.toList();
			sellerOptions.put(cartItemId, options);
		}

		// 5. 플랫폼 쿠폰 선택지
		List<OrderCouponOptionResponse> platformOptions = coupons.values().stream()
			.filter(CouponOrderInfo::isPlatformCoupon)
			.map(coupon -> platformOption(coupon, amountAfterSeller, appliedSellerCouponIds.values(), coupons))
			.sorted(BY_USABLE_THEN_DISCOUNT)
			.toList();

		return OrderCouponOptions.of(sellerOptions, platformOptions);
	}

	// ============================= Helper ====================================

	// 쓸 수 있는 쿠폰 먼저, 그 안에서는 할인이 큰 순서
	private static final Comparator<OrderCouponOptionResponse> BY_USABLE_THEN_DISCOUNT = Comparator
		.comparing(OrderCouponOptionResponse::isUsable).reversed()
		.thenComparing(Comparator.comparingLong(OrderCouponOptionResponse::getDiscountAmount).reversed());

	// 이 상품에 이 셀러 쿠폰을 고르면? (otherItemsAmount = 다른 상품들의 셀러 쿠폰 할인 후 금액)
	private OrderCouponOptionResponse sellerOption(CouponOrderInfo coupon, OrderItemCalculation item,
		long otherItemsAmount, Map<Long, Long> appliedSellerCouponIds, Long platformCouponId,
		Map<Long, CouponOrderInfo> coupons) {
		Long cartItemId = item.getCartItem().getCartItemId();
		long productAmount = item.getProductAmount();

		// 최소 주문 금액
		if (!coupon.isMinOrderAmountMet(productAmount)) {
			return OrderCouponOptionResponse.unusable(coupon, MIN_ORDER_AMOUNT_NOT_MET);
		}

		// 같은 쿠폰은 한 상품에만
		boolean usedOnOtherItem = appliedSellerCouponIds.entrySet().stream()
			.anyMatch(e -> !e.getKey().equals(cartItemId) && e.getValue().equals(coupon.getCustomerCouponId()));
		if (usedOnOtherItem) {
			return OrderCouponOptionResponse.unusable(coupon, USED_ON_OTHER_ITEM);
		}

		// 함께 쓰게 될 쿠폰 = 다른 상품의 셀러 쿠폰 + 플랫폼 쿠폰 (이 상품의 지금 쿠폰은 바뀌므로 제외)
		List<Long> others = new ArrayList<>();
		appliedSellerCouponIds.forEach((id, couponId) -> {
			if (!id.equals(cartItemId)) {
				others.add(couponId);
			}
		});
		if (platformCouponId != null) {
			others.add(platformCouponId);
		}
		if (!isStackableWith(coupon, others, coupons)) {
			return OrderCouponOptionResponse.unusable(coupon, NOT_STACKABLE);
		}

		// 할인 후에도 적용 중인 플랫폼 쿠폰의 최소 주문 금액을 채워야 함
		long discount = discount(coupon, productAmount);
		CouponOrderInfo platformCoupon = platformCouponId == null ? null : coupons.get(platformCouponId);
		if (platformCoupon != null
			&& !platformCoupon.isMinOrderAmountMet(otherItemsAmount + productAmount - discount)) {
			return OrderCouponOptionResponse.unusable(coupon, PLATFORM_MIN_ORDER_AMOUNT_NOT_MET);
		}

		return OrderCouponOptionResponse.usable(coupon, discount);
	}

	// 주문 전체에 이 플랫폼 쿠폰을 고르면?
	private OrderCouponOptionResponse platformOption(CouponOrderInfo coupon, long amountAfterSeller,
		Collection<Long> appliedSellerCouponIds, Map<Long, CouponOrderInfo> coupons) {
		if (!coupon.isMinOrderAmountMet(amountAfterSeller)) {
			return OrderCouponOptionResponse.unusable(coupon, MIN_ORDER_AMOUNT_NOT_MET);
		}
		if (!isStackableWith(coupon, appliedSellerCouponIds, coupons)) {
			return OrderCouponOptionResponse.unusable(coupon, NOT_STACKABLE);
		}
		return OrderCouponOptionResponse.usable(coupon, discount(coupon, amountAfterSeller));
	}

	// 다른 쿠폰과 같이 쓸 때 하나라도 중복 불가면 안 됨
	private boolean isStackableWith(CouponOrderInfo coupon, Collection<Long> otherCouponIds,
		Map<Long, CouponOrderInfo> coupons) {
		if (otherCouponIds.isEmpty()) {
			return true;
		}
		if (!coupon.isStackable()) {
			return false;
		}
		return otherCouponIds.stream()
			.map(coupons::get)
			.filter(Objects::nonNull)
			.allMatch(CouponOrderInfo::isStackable);
	}

	// 할인 금액은 0 이상, 대상 금액 이하
	private long discount(CouponOrderInfo coupon, long amount) {
		return Math.max(0, Math.min(coupon.calculateDiscount(amount), amount));
	}
}
