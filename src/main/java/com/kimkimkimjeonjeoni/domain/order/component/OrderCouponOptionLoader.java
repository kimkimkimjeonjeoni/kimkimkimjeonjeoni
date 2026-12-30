package com.kimkimkimjeonjeoni.domain.order.component;

import java.time.LocalDateTime;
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
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSellerCouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCouponOptionResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderCouponOptionLoader {

	private static final String MIN_ORDER_AMOUNT_NOT_MET = "최소 주문 금액 미달";
	private static final String PLATFORM_MIN_ORDER_AMOUNT_NOT_MET = "플랫폼 쿠폰 최소 금액 미달";
	private static final String USED_ON_OTHER_ITEM = "다른 상품에 적용 중";
	private static final String NOT_STACKABLE = "다른 쿠폰과 함께 쓸 수 없음";

	private final OrderCouponService orderCouponService;
	private final OrderCouponResolver orderCouponResolver;

	public OrderCouponOptions load(Long customerId, OrderTarget target,
		List<OrderSellerCouponUpdateRequest> sellerCoupons, OrderCalculation calculation) {

		// 1. 사용 가능 쿠폰
		Map<Long, CouponOrderInfo> coupons = orderCouponService.findUsableCouponOrderInfoList(customerId).stream()
			.collect(Collectors.toMap(CouponOrderInfo::getCustomerCouponId, Function.identity(),
				(a, b) -> a, LinkedHashMap::new));

		// 2. 주문서에서 직접 고른 셀러 쿠폰 : Map<장바구니 상품 ID, 회원 쿠폰 ID (null이면 해제)>
		Map<Long, Long> overrides = orderCouponResolver.extractOverrides(target, sellerCoupons);

		// 3. 상품별 셀러 쿠폰 선택지
		Map<Long, List<OrderCouponOptionResponse>> sellerOptions = new HashMap<>();
		for (OrderItemCalculation item : calculation.getItems()) {
			Long cartItemId = item.getCartItem().getCartItemId();
			List<OrderCouponOptionResponse> options = coupons.values().stream()
				.filter(coupon -> coupon.isSellerCouponOf(item.getProduct().getBrandId()))
				.map(coupon -> createSellerOption(coupon, item, target, overrides, calculation, coupons))
				.sorted(BY_USABLE_THEN_DISCOUNT)
				.toList();
			sellerOptions.put(cartItemId, options);
		}

		// 4. 플랫폼 쿠폰 선택지
		List<OrderCouponOptionResponse> platformOptions = coupons.values().stream()
			.filter(CouponOrderInfo::isPlatformCoupon)
			.map(coupon -> createPlatformOption(coupon, target, overrides, calculation, coupons))
			.sorted(BY_USABLE_THEN_DISCOUNT)
			.toList();

		return OrderCouponOptions.of(sellerOptions, platformOptions);
	}

	// ============================= Helper ====================================

	// 쓸 수 있는 쿠폰 먼저, 그 안에서는 할인이 큰 순서
	private static final Comparator<OrderCouponOptionResponse> BY_USABLE_THEN_DISCOUNT = Comparator
		.comparing(OrderCouponOptionResponse::isUsable).reversed()
		.thenComparing(Comparator.comparingLong(OrderCouponOptionResponse::getDiscountAmount).reversed());

	// 이 상품에 이 셀러 쿠폰을 고르면? (고른 뒤 다시 정해지는 전체 쿠폰 조합을 기준으로 판단)
	private OrderCouponOptionResponse createSellerOption(CouponOrderInfo coupon, OrderItemCalculation item,
		OrderTarget target, Map<Long, Long> overrides, OrderCalculation calculation,
		Map<Long, CouponOrderInfo> coupons) {
		Long cartItemId = item.getCartItem().getCartItemId();
		Long couponId = coupon.getCustomerCouponId();

		// 최소 주문 금액
		if (!coupon.isMinOrderAmountMet(item.getProductAmount())) {
			return OrderCouponOptionResponse.createUnusableOption(coupon, MIN_ORDER_AMOUNT_NOT_MET);
		}

		// 다른 상품에 직접 고른 쿠폰 (장바구니에 저장만 된 쿠폰은 이 상품으로 옮겨진다)
		boolean chosenForOtherItem = overrides.entrySet().stream()
			.anyMatch(e -> !e.getKey().equals(cartItemId) && couponId.equals(e.getValue()));
		if (chosenForOtherItem) {
			return OrderCouponOptionResponse.createUnusableOption(coupon, USED_ON_OTHER_ITEM);
		}

		// 고른 뒤의 상품별 셀러 쿠폰
		Map<Long, Long> nextOverrides = new HashMap<>(overrides);
		nextOverrides.put(cartItemId, couponId);
		Map<Long, Long> nextCouponIds = orderCouponResolver.resolveSellerCouponIds(target, nextOverrides, coupons,
			calculation.getPlatformCouponId(), LocalDateTime.now());

		// 함께 쓰게 될 쿠폰 = 다른 상품의 셀러 쿠폰 + 플랫폼 쿠폰
		List<Long> others = new ArrayList<>(nextCouponIds.values());
		others.remove(couponId);
		if (calculation.getPlatformCouponId() != null) {
			others.add(calculation.getPlatformCouponId());
		}
		if (!isStackableWith(coupon, others, coupons)) {
			return OrderCouponOptionResponse.createUnusableOption(coupon, NOT_STACKABLE);
		}

		// 할인 후에도 적용 중인 플랫폼 쿠폰의 최소 주문 금액을 채워야 함
		CouponOrderInfo platformCoupon = findCoupon(coupons, calculation.getPlatformCouponId());
		if (platformCoupon != null
			&& !platformCoupon.isMinOrderAmountMet(calculateAmountAfterSeller(calculation, nextCouponIds, coupons))) {
			return OrderCouponOptionResponse.createUnusableOption(coupon, PLATFORM_MIN_ORDER_AMOUNT_NOT_MET);
		}

		return OrderCouponOptionResponse.createUsableOption(coupon, discount(coupon, item.getProductAmount()));
	}

	// 주문 전체에 이 플랫폼 쿠폰을 고르면? (함께 쓸 수 없는 저장 쿠폰은 빠지므로, 고른 뒤의 셀러 쿠폰을 기준으로 판단)
	private OrderCouponOptionResponse createPlatformOption(CouponOrderInfo coupon, OrderTarget target,
		Map<Long, Long> overrides, OrderCalculation calculation, Map<Long, CouponOrderInfo> coupons) {
		Map<Long, Long> nextCouponIds = orderCouponResolver.resolveSellerCouponIds(target, overrides, coupons,
			coupon.getCustomerCouponId(), LocalDateTime.now());
		long amountAfterSeller = calculateAmountAfterSeller(calculation, nextCouponIds, coupons);

		if (!coupon.isMinOrderAmountMet(amountAfterSeller)) {
			return OrderCouponOptionResponse.createUnusableOption(coupon, MIN_ORDER_AMOUNT_NOT_MET);
		}
		if (!isStackableWith(coupon, nextCouponIds.values(), coupons)) {
			return OrderCouponOptionResponse.createUnusableOption(coupon, NOT_STACKABLE);
		}
		return OrderCouponOptionResponse.createUsableOption(coupon, discount(coupon, amountAfterSeller));
	}

	// 셀러 쿠폰 할인 후 주문 금액 (계산기와 같음)
	private long calculateAmountAfterSeller(OrderCalculation calculation, Map<Long, Long> sellerCouponIds,
		Map<Long, CouponOrderInfo> coupons) {
		return calculation.getItems().stream()
			.mapToLong(item -> {
				CouponOrderInfo coupon = findCoupon(coupons, sellerCouponIds.get(item.getCartItem().getCartItemId()));
				return item.getProductAmount() - discount(coupon, item.getProductAmount());
			})
			.sum();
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

	private CouponOrderInfo findCoupon(Map<Long, CouponOrderInfo> coupons, Long couponId) {
		return couponId == null ? null : coupons.get(couponId);
	}

	// 할인 금액은 0 이상, 대상 금액 이하 (쿠폰이 없으면 0)
	private long discount(CouponOrderInfo coupon, long amount) {
		if (coupon == null || !coupon.isMinOrderAmountMet(amount)) {
			return 0;
		}
		return Math.max(0, Math.min(coupon.calculateDiscount(amount), amount));
	}
}
