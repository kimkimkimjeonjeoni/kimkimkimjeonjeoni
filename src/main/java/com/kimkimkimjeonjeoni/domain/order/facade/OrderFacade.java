package com.kimkimkimjeonjeoni.domain.order.facade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculator;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSellerCouponRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderFacade {

	private final OrderCalculator orderCalculator;
	//private final OrderService orderService;
	//private final PaymentService paymentService;
	private final CustomerService customerService;
	private final CartService cartService;
	private final CustomerProductService productService;
	private final OrderCouponService couponService;

	// 기능 : 주문서 미리보기
	public OrderPreviewResponse findOrderPreview(Long customerId, OrderPreviewRequest request) {

		// 1. 회원 조회
		CustomerOrderInfo customer = customerService.findCustomerOrderInfo(customerId);

		// 2. 금액 계산
		OrderCalculation calculation = calculateOrder(customerId, request.getCartItemIds(),
			request.getPlatformCouponId(), request.getSellerCoupons(), true);

		return OrderPreviewResponse.of(calculation, customer);
	}

	// ================================= Helper =======================================

	// 장바구니 검증 -> 상품 검증 -> 쿠폰 검증 -> 금액 계산
	private OrderCalculation calculateOrder(Long customerId, List<Long> cartItemIds, Long platformCouponId,
		List<OrderSellerCouponRequest> sellerCoupons, boolean skipInvalidSaved) {

		// 2-1. 장바구니 검증
		List<CartItemInfo> cartItems = cartService.findCartItemList(customerId, cartItemIds);
		if (cartItems.isEmpty()) {
			throw new BusinessException(OrderErrorCode.CART_EMPTY);
		}

		// 2-2. 상품 검증
		List<Long> productIds = cartItems.stream().map(CartItemInfo::getProductId).distinct().toList();
		Map<Long, ProductOrderInfo> products = productService.findProductOrderInfoMap(productIds);
		validateOrderableProducts(cartItems, products);

		// 2-3 쿠폰 검증
		Map<Long, Long> sellerCouponIds = resolveSellerCouponIds(customerId, cartItems, products, sellerCoupons,
			skipInvalidSaved);
		validateCouponList(customerId, cartItems, products, sellerCouponIds, platformCouponId);

		// 2-4 금액 계산
		return orderCalculator.calculate(cartItems, products, sellerCouponIds, platformCouponId);
	}

	// 주문할 수 없는 상품이 있으면 예외
	private void validateOrderableProducts(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products) {
		for (CartItemInfo cartItem : cartItems) {
			ProductOrderInfo product = products.get(cartItem.getProductId());
			if (product == null) {
				throw new BusinessException(OrderErrorCode.PRODUCT_NOT_ORDERABLE);
			}
			if (cartItem.getQuantity() > product.getStock()) {
				throw new BusinessException(OrderErrorCode.INSUFFICIENT_STOCK);
			}
		}
	}

	// 주문서에서 쿠폰 바꾸면 적용, 없으면 장바구니에 저장된 쿠폰 사용
	// skipInvalidSaved = true (미리보기)
	// skipInvalidSaved = false (주문 생성)
	private Map<Long, Long> resolveSellerCouponIds(Long customerId, List<CartItemInfo> cartItems,
		Map<Long, ProductOrderInfo> products, List<OrderSellerCouponRequest> sellerCoupons, boolean skipInvalidSaved) {

		// Map<CartItemId, CouponId> : 주문서에서 적용한 쿠폰
		Map<Long, Long> overrides = new HashMap<>();
		for (OrderSellerCouponRequest sellerCoupon : sellerCoupons) {
			overrides.put(sellerCoupon.getCartItemId(), sellerCoupon.getCustomerCouponId());
		}

		Set<Long> orderedCartItemIds = cartItems.stream().map(CartItemInfo::getCartItemId).collect(Collectors.toSet());
		if (!orderedCartItemIds.containsAll(overrides.keySet())) {
			throw new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND);
		}

		// 주문서에서 다른 상품에 옮겨 적용한 쿠폰
		Set<Long> chosenCouponIds = overrides.values().stream()
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());

		Map<Long, Long> sellerCouponIds = new HashMap<>();
		for (CartItemInfo cartItem : cartItems) {
			Long cartItemId = cartItem.getCartItemId();

			// 주문서에서 직접 선택한 쿠폰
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

			// 미리보기: 사용할 수 없는 저장 쿠폰은 제외
			if (skipInvalidSaved) {
				ProductOrderInfo product = products.get(cartItem.getProductId());
				long amount = product.getPrice() * cartItem.getQuantity();
				if (chosenCouponIds.contains(savedId)
					|| sellerCouponIds.containsValue(savedId)
					|| !couponService.isSellerCouponApplicable(customerId, savedId, product.getBrandId(), amount)) {
					continue;
				}
			}
			sellerCouponIds.put(cartItemId, savedId);
		}
		return sellerCouponIds;
	}

	// 쿠폰별 사용 가능 여부 검증
	private void validateCouponList(Long customerId, List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		Map<Long, Long> sellerCouponIds, Long platformCouponId) {

		// 중복 검증
		List<Long> couponIds = new ArrayList<>(sellerCouponIds.values());
		if (platformCouponId != null) {
			couponIds.add(platformCouponId);
		}
		if (couponIds.size() != new HashSet<>(couponIds).size()) {
			throw new BusinessException(OrderErrorCode.DUPLICATE_COUPON_USE);
		}

		Map<Long, Long> brandIdBySellerCouponId = extractSellerCouponBrandIds(cartItems, products, sellerCouponIds);
		if (!brandIdBySellerCouponId.isEmpty()) {
			couponService.validateSellerCouponList(customerId, brandIdBySellerCouponId);
		}
		if (platformCouponId != null) {
			couponService.validatePlatformCoupon(customerId, platformCouponId);
		}

		if (couponIds.size() > 1 && couponService.hasNonStackableCoupon(customerId, couponIds)) {
			throw new BusinessException(OrderErrorCode.COUPON_NOT_STACKABLE);
		}
	}

	// 셀러 쿠폰 ID (적용된 상품의 브랜드 ID -> 브랜드 일치 검증용)
	private Map<Long, Long> extractSellerCouponBrandIds(List<CartItemInfo> cartItems,
		Map<Long, ProductOrderInfo> products,
		Map<Long, Long> sellerCouponIds) {

		Map<Long, Long> brandIds = new HashMap<>();
		for (CartItemInfo cartItem : cartItems) {
			Long couponId = sellerCouponIds.get(cartItem.getCartItemId());
			if (couponId != null) {
				brandIds.put(couponId, products.get(cartItem.getProductId()).getBrandId());
			}
		}
		return brandIds;
	}

}
