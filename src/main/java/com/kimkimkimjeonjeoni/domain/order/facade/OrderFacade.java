package com.kimkimkimjeonjeoni.domain.order.facade;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculator;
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
	public OrderPreviewResponse findOrderPreview(Long customerId, List<Long> cartItemIds, Long platformCouponId) {
		// 1. 회원 조회
		CustomerOrderInfo customer = customerService.findCustomerOrderInfo(customerId);

		// 2. 장바구니
		List<CartItemInfo> cartItems = cartService.findCartItemList(customerId, cartItemIds);
		if (cartItems.isEmpty()) {
			throw new BusinessException(OrderErrorCode.CART_EMPTY);
		}

		// 3. 상품 조회
		Map<Long, ProductOrderInfo> products = productService.findProductOrderInfoMap(extractProductIds(cartItems));

		// 4. 쿠폰 검증
		validateCouponList(customerId, cartItems, products, platformCouponId);

		// 5. 금액 계산
		OrderCalculation calculation = orderCalculator.calculate(cartItems, products, platformCouponId);

		return OrderPreviewResponse.of(calculation, customer);
	}

	// ================================= Helper =======================================

	// 같은 쿠폰을 두 번 이상 사용할 수 없음
	private void validateDuplicateCoupon(List<CartItemInfo> cartItems, Long platformCouponId) {
		List<Long> couponIds = new ArrayList<>(cartItems.stream()
			.map(CartItemInfo::getSellerCouponId)
			.filter(Objects::nonNull)
			.toList());

		if (platformCouponId != null) {
			couponIds.add(platformCouponId);
		}

		if (couponIds.size() != new HashSet<>(couponIds).size()) {
			throw new BusinessException(OrderErrorCode.DUPLICATE_COUPON_USE);
		}
	}

	// 장바구니 항목의 상품 id 수집
	private List<Long> extractProductIds(List<CartItemInfo> cartItems) {
		return cartItems.stream()
			.map(CartItemInfo::getProductId)
			.distinct()
			.toList();
	}

	// 중복 사용 검증 후, 쿠폰별 사용 가능 여부 검증
	private void validateCouponList(Long customerId, List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		Long platformCouponId) {
		validateDuplicateCoupon(cartItems, platformCouponId);

		Map<Long, Long> sellerCouponIds = extractSellerCouponIds(cartItems, products);

		if (!sellerCouponIds.isEmpty()) {
			couponService.validateSellerCouponList(customerId, sellerCouponIds);
		}

		if (platformCouponId != null) {
			couponService.validatePlatformCoupon(customerId, platformCouponId);
		}
	}

	// 셀러 쿠폰 ID
	private Map<Long, Long> extractSellerCouponIds(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products) {
		Map<Long, Long> brandIds = new HashMap<>();

		for (CartItemInfo cartItem : cartItems) {
			ProductOrderInfo product = products.get(cartItem.getProductId());
			if (product == null) {
				throw new BusinessException(OrderErrorCode.PRODUCT_NOT_ORDERABLE);
			}
			if (cartItem.getSellerCouponId() != null) {
				brandIds.put(cartItem.getSellerCouponId(), product.getBrandId());
			}
		}

		return brandIds;
	}

}
