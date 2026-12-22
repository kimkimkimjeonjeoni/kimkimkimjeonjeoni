package com.kimkimkimjeonjeoni.domain.order.facade;

import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculator;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderFacade {

	//private final OrderService orderService;
	private final OrderCalculator orderCalculator;
	private final CustomerService customerService;
	private final ProductService productService;

	// 기능 : 주문서 미리보기
	public OrderPreviewResponse findOrderPreview(Long customerId, List<Long> cartItemIds, Long platformCouponId) {
		// 1. 회원 조회
		Customer customer = customerService.findCustomer(customerId);

		// 2. 장바구니 + 상품 조회
		List<CartItemInfo> cartItems = cartService.findCartItemList(customerId, cartItemIds);
		Map<Long, ProductOrderInfo> products = productService.findProductOrderInfoMap(extractProductIds(cartItems));

		// 3. 쿠폰 검증
		List<Long> couponIds = collectCouponIds(cartItems, platformCouponId);

		// 4. 금액 계산
		OrderCalculation calculation = orderCalculator.calculate(cartItems, products, platformCouponId);

		return OrderPreviewResponse.of(calculation, customer.getAddress());
	}

	// ================================= Helper =======================================

	private List<Long> collectCouponIds(List<CartItemInfo> cartItems, Long platformCouponInfo) {
		List<Long> couponIds = new ArrayList<>(cartItems.stream()
			.map(CartItemInfo::getMarketCouponId)
			.filter(Objects::nonNull)
			.toList()
		);

		if (platformCouponInfo != null) {
			couponIds.add(platformCouponInfo);
		}

		return couponIds;
	}

}
