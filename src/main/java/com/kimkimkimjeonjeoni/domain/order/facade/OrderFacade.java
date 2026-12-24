package com.kimkimkimjeonjeoni.domain.order.facade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;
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

	//private final OrderService orderService;
	private final OrderCalculator orderCalculator;
	private final CustomerService customerService;
	private final CartService cartService;
	private final CustomerProductService productService;
	private final CustomerCouponService couponService;

	// 기능 : 주문서 미리보기
	public OrderPreviewResponse findOrderPreview(Long customerId, OrderPreviewRequest request) {
		// 1. 회원 조회
		CustomerOrderInfo customer = customerService.findCustomerOrderInfo(customerId);

		// 2. 장바구니
		List<CartItemInfo> cartItems = cartService.findCartItemList(customerId, request.getCartItemIds());
		if (cartItems.isEmpty()) {
			throw new BusinessException(OrderErrorCode.CART_EMPTY);
		}

		// 3. 상품 조회 + 주문 가능 여부
		Map<Long, ProductOrderInfo> products = productService.findProductOrderInfoMap(extractProductIds(cartItems));
		validateOrderableProducts(cartItems, products);

		// 4. 상품별 셀러 쿠폰 결정
		Map<Long, Long> sellerCouponIds = resolveSellerCouponIds(cartItems, request.getSellerCoupons());

		// 5. 쿠폰 검증
		validateCouponList(customerId, cartItems, products, sellerCouponIds, request.getPlatformCouponId());

		// 6. 금액 계산
		OrderCalculation calculation = orderCalculator.calculate(cartItems, products, sellerCouponIds,
			request.getPlatformCouponId());

		return OrderPreviewResponse.of(calculation, customer);
	}

	// ================================= Helper =======================================

	// 장바구니 항목의 상품 id 수집
	private List<Long> extractProductIds(List<CartItemInfo> cartItems) {
		return cartItems.stream()
			.map(CartItemInfo::getProductId)
			.distinct()
			.toList();
	}

	// 주문할 수 없는 상품이 있으면 예외
	private void validateOrderableProducts(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products) {
		boolean missingProduct = cartItems.stream()
			.anyMatch(cartItem -> !products.containsKey(cartItem.getProductId()));
		if (missingProduct) {
			throw new BusinessException(OrderErrorCode.PRODUCT_NOT_ORDERABLE);
		}
	}

	// 주문서에서 쿠폰 바꾸면 적용, 없으면 장바구니에 저장된 쿠폰 사용
	private Map<Long, Long> resolveSellerCouponIds(List<CartItemInfo> cartItems,
		List<OrderSellerCouponRequest> sellerCoupons) {

		// Map<CartItemId, CouponId>
		Map<Long, Long> overrides = new HashMap<>();
		for (OrderSellerCouponRequest sellerCoupon : sellerCoupons) {
			overrides.put(sellerCoupon.getCartItemId(), sellerCoupon.getCustomerCouponId());
		}

		Set<Long> orderedCartItemIds = cartItems.stream().map(CartItemInfo::getCartItemId).collect(Collectors.toSet());
		if (!orderedCartItemIds.containsAll(overrides.keySet())) {
			throw new BusinessException(CartErrorCode.CART_ITEM_NOT_FOUND);
		}

		Map<Long, Long> sellerCouponIds = new HashMap<>();
		for (CartItemInfo cartItem : cartItems) {
			Long couponId = overrides.containsKey(cartItem.getCartItemId())
				? overrides.get(cartItem.getCartItemId())
				: cartItem.getSellerCouponId();
			if (couponId != null) {
				sellerCouponIds.put(cartItem.getCartItemId(), couponId);
			}
		}
		return sellerCouponIds;
	}

	// 중복 사용 검증 후, 쿠폰별 사용 가능 여부 검증
	private void validateCouponList(Long customerId, List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		Map<Long, Long> sellerCouponIds, Long platformCouponId) {

		validateDuplicateCoupon(sellerCouponIds, platformCouponId);

		Map<Long, Long> brandIdBySellerCouponId = extractSellerCouponIds(cartItems, products, sellerCouponIds);

		if (!sellerCouponIds.isEmpty()) {
			couponService.validateSellerCouponList(customerId, brandIdBySellerCouponId);
		}

		if (platformCouponId != null) {
			couponService.validatePlatformCoupon(customerId, platformCouponId);
		}
	}

	// 같은 쿠폰을 두 번 이상 사용할 수 없음
	private void validateDuplicateCoupon(Map<Long, Long> sellerCouponIds, Long platformCouponId) {
		List<Long> couponIds = new ArrayList<>(sellerCouponIds.values());

		if (platformCouponId != null) {
			couponIds.add(platformCouponId);
		}

		if (couponIds.size() != new HashSet<>(couponIds).size()) {
			throw new BusinessException(OrderErrorCode.DUPLICATE_COUPON_USE);
		}
	}

	// 셀러 쿠폰 ID (적용된 상품의 브랜드 ID -> 브랜드 일치 검증용)
	private Map<Long, Long> extractSellerCouponIds(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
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
