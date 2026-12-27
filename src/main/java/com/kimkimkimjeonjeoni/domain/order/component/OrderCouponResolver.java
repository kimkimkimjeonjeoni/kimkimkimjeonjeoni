package com.kimkimkimjeonjeoni.domain.order.component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.coupon.dto.info.CouponOrderInfo;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSellerCouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderCouponResolver {

	private final OrderCouponService couponService;

	// 미리보기 : 지금 쓸 수 없는 저장 쿠폰은 예외 없이 제외
	public OrderCoupons resolveForPreview(Long customerId, OrderTarget target,
		List<OrderSellerCouponUpdateRequest> sellerCoupons, Long platformCouponId) {
		return resolve(customerId, target, sellerCoupons, platformCouponId, true);
	}

	// 주문 생성: 쓸 수 없는 쿠폰이면 예외
	public OrderCoupons resolveForOrder(Long customerId, OrderTarget target,
		List<OrderSellerCouponUpdateRequest> sellerCoupons, Long platformCouponId) {
		return resolve(customerId, target, sellerCoupons, platformCouponId, false);
	}

	private OrderCoupons resolve(Long customerId, OrderTarget target,
		List<OrderSellerCouponUpdateRequest> sellerCoupons, Long platformCouponId, boolean skipInvalidSaved) {
		LocalDateTime now = LocalDateTime.now();
		Map<Long, Long> overrides = extractOverrides(target, sellerCoupons);

		// 필요한 쿠폰을 한 번에 조회
		Map<Long, CouponOrderInfo> coupons = findCouponMap(customerId, target, overrides, platformCouponId);

		Map<Long, Long> sellerCouponIds = resolveSellerCouponIds(target, overrides, coupons, skipInvalidSaved, now);
		validateNoDuplicate(sellerCouponIds.values(), platformCouponId);

		Map<Long, CouponOrderInfo> sellerCouponsByCartItemId = new HashMap<>();
		sellerCouponIds.forEach(
			(cartItemId, couponId) -> sellerCouponsByCartItemId.put(cartItemId, getCoupon(coupons, couponId)));
		validateSellerCoupons(target, sellerCouponsByCartItemId, now);

		CouponOrderInfo platformCoupon = null;
		if (platformCouponId != null) {
			platformCoupon = getCoupon(coupons, platformCouponId);
			platformCoupon.validatePlatformCoupon(now);
		}

		validateStackable(sellerCouponsByCartItemId.values(), platformCoupon);
		return OrderCoupons.of(sellerCouponsByCartItemId, platformCoupon);
	}

	// 주문서에서 직접 고른 쿠폰 : Map<장바구니 상품 ID, 쿠폰 ID (null이면 해제)>
	private Map<Long, Long> extractOverrides(OrderTarget target, List<OrderSellerCouponUpdateRequest> sellerCoupons) {
		Map<Long, Long> overrides = new HashMap<>();
		for (OrderSellerCouponUpdateRequest sellerCoupon : sellerCoupons) {
			overrides.put(sellerCoupon.getCartItemId(), sellerCoupon.getCustomerCouponId());
		}

		// 미리보기에서 제외된 상품의 쿠폰 선택은 무시
		target.getExcludedCartItemIds().forEach(overrides::remove);

		Set<Long> orderedCartItemIds = target.getCartItems().stream()
			.map(CartItemInfo::getCartItemId)
			.collect(Collectors.toSet());
		if (!orderedCartItemIds.containsAll(overrides.keySet())) {
			throw new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND);
		}
		return overrides;
	}

	// 직접 고른 쿠폰 + 저장된 쿠폰 + 플랫폼 쿠폰 조회
	private Map<Long, CouponOrderInfo> findCouponMap(Long customerId, OrderTarget target, Map<Long, Long> overrides,
		Long platformCouponId) {
		Set<Long> couponIds = new HashSet<>(overrides.values());
		for (CartItemInfo cartItem : target.getCartItems()) {
			if (!overrides.containsKey(cartItem.getCartItemId())) {
				couponIds.add(cartItem.getSellerCouponId());
			}
		}
		couponIds.add(platformCouponId);
		couponIds.remove(null);
		return couponIds.isEmpty() ? Map.of() : couponService.findCouponOrderInfoMap(customerId, couponIds);
	}

	// 상품별 셀러 쿠폰 결정
	// skipInvalidSaved = true (미리보기)
	// skipInvalidSaved = false (주문 생성)
	private Map<Long, Long> resolveSellerCouponIds(OrderTarget target, Map<Long, Long> overrides,
		Map<Long, CouponOrderInfo> coupons, boolean skipInvalidSaved, LocalDateTime now) {

		// 이미 쓰기로 한 쿠폰 (직접 고른 쿠폰이 저장된 쿠폰보다 우선)
		Set<Long> takenCouponIds = overrides.values().stream()
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());

		Map<Long, Long> sellerCouponIds = new LinkedHashMap<>();
		for (CartItemInfo cartItem : target.getCartItems()) {
			Long cartItemId = cartItem.getCartItemId();

			// 주문서에서 직접 고른 쿠폰
			if (overrides.containsKey(cartItemId)) {
				Long chosenId = overrides.get(cartItemId);
				if (chosenId != null) {
					sellerCouponIds.put(cartItemId, chosenId);
				}
				continue;
			}

			// 장바구니에 저장된 쿠폰
			Long savedId = cartItem.getSellerCouponId();
			if (savedId == null) {
				continue;
			}
			if (skipInvalidSaved && (takenCouponIds.contains(savedId)
				|| !isSavedCouponUsable(target, cartItem, coupons.get(savedId), now))) {
				continue;
			}
			sellerCouponIds.put(cartItemId, savedId);
			takenCouponIds.add(savedId);
		}
		return sellerCouponIds;
	}

	// 저장 쿠폰을 미리보기에 쓸 수 있는지
	private boolean isSavedCouponUsable(OrderTarget target, CartItemInfo cartItem, CouponOrderInfo coupon,
		LocalDateTime now) {
		if (coupon == null) {
			return false;
		}
		ProductOrderInfo product = target.getProducts().get(cartItem.getProductId());
		long amount = product.calculateAmount(cartItem.getQuantity());
		return coupon.isSellerCouponApplicable(product.getBrandId(), amount, now);
	}

	// 본인 쿠폰이 아니거나 없으면 예외
	private CouponOrderInfo getCoupon(Map<Long, CouponOrderInfo> coupons, Long couponId) {
		CouponOrderInfo coupon = coupons.get(couponId);
		if (coupon == null) {
			throw new BusinessException(CouponErrorCode.COUPON_NOT_FOUND);
		}
		return coupon;
	}

	// 같은 쿠폰 중복 사용 검증
	private void validateNoDuplicate(Collection<Long> sellerCouponIds, Long platformCouponId) {
		List<Long> couponIds = new ArrayList<>(sellerCouponIds);
		if (platformCouponId != null) {
			couponIds.add(platformCouponId);
		}
		if (couponIds.size() != new HashSet<>(couponIds).size()) {
			throw new BusinessException(OrderErrorCode.DUPLICATE_COUPON_USE);
		}
	}

	// 셀러 쿠폰 검증
	private void validateSellerCoupons(OrderTarget target, Map<Long, CouponOrderInfo> sellerCouponsByCartItemId,
		LocalDateTime now) {
		for (CartItemInfo cartItem : target.getCartItems()) {
			CouponOrderInfo coupon = sellerCouponsByCartItemId.get(cartItem.getCartItemId());
			if (coupon != null) {
				coupon.validateSellerCoupon(target.getProducts().get(cartItem.getProductId()).getBrandId(), now);
			}
		}
	}

	// 함께 사용할 수 없는 쿠폰 검증
	private void validateStackable(Collection<CouponOrderInfo> sellerCoupons, CouponOrderInfo platformCoupon) {
		List<CouponOrderInfo> coupons = new ArrayList<>(sellerCoupons);
		if (platformCoupon != null) {
			coupons.add(platformCoupon);
		}
		if (coupons.size() > 1 && coupons.stream().anyMatch(coupon -> !coupon.isStackable())) {
			throw new BusinessException(OrderErrorCode.COUPON_NOT_STACKABLE);
		}
	}
}
