package com.kimkimkimjeonjeoni.domain.order.component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderTargetLoader {

	private final CartService cartService;
	private final CustomerProductService productService;

	// 미리보기 : 장바구니 전체 주문이면 주문할 수 없는 상품은 제외
	public OrderTarget loadForPreview(Long customerId, List<Long> cartItemIds) {
		List<CartItemInfo> cartItems = findCartItemList(customerId, cartItemIds);
		Map<Long, ProductOrderInfo> products = findProductMap(cartItems);

		if (!cartItemIds.isEmpty()) {
			validateOrderable(cartItems, products);
			return OrderTarget.of(cartItems, products, List.of());
		}

		// true: 주문 가능, false: 제외
		Map<Boolean, List<CartItemInfo>> partitioned = cartItems.stream().collect(
			Collectors.partitioningBy(cartItem -> isOrderable(cartItem, products.get(cartItem.getProductId()))));

		List<CartItemInfo> orderable = partitioned.get(true);
		if (orderable.isEmpty()) {
			throw new BusinessException(OrderErrorCode.NO_ORDERABLE_ITEM);
		}
		List<Long> excludedCartItemIds = partitioned.get(false).stream()
			.map(CartItemInfo::getCartItemId)
			.toList();
		return OrderTarget.of(orderable, products, excludedCartItemIds);
	}

	// 주문 생성 : 주문할 수 없는 상품이 하나라도 있으면 예외
	public OrderTarget loadForOrder(Long customerId, List<Long> cartItemIds) {
		List<CartItemInfo> cartItems = findCartItemList(customerId, cartItemIds);
		Map<Long, ProductOrderInfo> products = findProductMap(cartItems);
		validateOrderable(cartItems, products);
		return OrderTarget.of(cartItems, products, List.of());
	}

	// 장바구니 상품 조회
	private List<CartItemInfo> findCartItemList(Long customerId, List<Long> cartItemIds) {
		List<CartItemInfo> cartItems = cartService.findCartItemList(customerId, cartItemIds);
		if (cartItems.isEmpty()) {
			throw new BusinessException(OrderErrorCode.CART_EMPTY);
		}
		return cartItems;
	}

	// 상품 정보 조회
	private Map<Long, ProductOrderInfo> findProductMap(List<CartItemInfo> cartItems) {
		List<Long> productIds = cartItems.stream().map(CartItemInfo::getProductId).distinct().toList();
		return productService.findProductOrderInfoMap(productIds);
	}

	// 상품별 주문 가능한지 검증
	private void validateOrderable(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products) {
		for (CartItemInfo cartItem : cartItems) {
			ProductOrderInfo product = products.get(cartItem.getProductId());
			if (!isOnSale(product)) {
				throw new BusinessException(OrderErrorCode.PRODUCT_NOT_ORDERABLE);
			}
			if (!hasEnoughStock(cartItem, product)) {
				throw new BusinessException(OrderErrorCode.INSUFFICIENT_STOCK);
			}
		}
	}

	// 주문할 수 있는지 (예외 없이 확인)
	private boolean isOrderable(CartItemInfo cartItem, ProductOrderInfo product) {
		return isOnSale(product) && hasEnoughStock(cartItem, product);
	}

	// 판매 중인 상품인지
	private boolean isOnSale(ProductOrderInfo product) {
		return product != null;
	}

	// 담은 수량이 재고 이하인지
	private boolean hasEnoughStock(CartItemInfo cartItem, ProductOrderInfo product) {
		return cartItem.getQuantity() <= product.getStock();
	}

}
