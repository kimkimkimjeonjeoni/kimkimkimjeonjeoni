package com.kimkimkimjeonjeoni.domain.order.component;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderTargetLoader {

	private final CartService cartService;
	private final CustomerProductService productService;
	private final TimeSaleService timeSaleService;

	// 미리보기 : 장바구니 전체 주문이면 주문할 수 없는 상품은 제외
	public OrderTarget loadForPreview(Long customerId, List<Long> cartItemIds) {
		List<CartItemInfo> cartItems = findCartItemList(customerId, cartItemIds);
		Map<Long, ProductOrderInfo> originalProducts = findProductMap(findProductIdList(cartItems));
		Map<Long, TimeSaleOrderInfo> timeSales = findTimeSaleMap(originalProducts);
		Map<Long, ProductOrderInfo> products = applySalePrice(originalProducts, timeSales);

		if (!cartItemIds.isEmpty()) {
			validateOrderable(cartItems, products, timeSales);
			return OrderTarget.of(cartItems, products, List.of(), timeSales, originalProducts);
		}

		// true: 주문 가능, false: 제외
		Map<Boolean, List<CartItemInfo>> partitioned = cartItems.stream().collect(Collectors.partitioningBy(
			cartItem -> isOrderable(cartItem, products.get(cartItem.getProductId()), timeSales)));

		List<CartItemInfo> orderable = partitioned.get(true);
		if (orderable.isEmpty()) {
			throw new BusinessException(OrderErrorCode.NO_ORDERABLE_ITEM);
		}
		List<Long> excludedCartItemIds = partitioned.get(false).stream()
			.map(CartItemInfo::getCartItemId)
			.toList();
		return OrderTarget.of(orderable, products, excludedCartItemIds, timeSales, originalProducts);
	}

	// 주문 생성 : 주문할 수 없는 상품이 하나라도 있으면 예외
	public OrderTarget loadForOrder(Long customerId, List<Long> cartItemIds) {
		List<CartItemInfo> cartItems = findCartItemList(customerId, cartItemIds);
		Map<Long, ProductOrderInfo> originalProducts = findProductMap(findProductIdList(cartItems));
		Map<Long, TimeSaleOrderInfo> timeSales = findTimeSaleMap(originalProducts);
		Map<Long, ProductOrderInfo> products = applySalePrice(originalProducts, timeSales);
		validateOrderable(cartItems, products, timeSales);
		return OrderTarget.of(cartItems, products, List.of(), timeSales, originalProducts);
	}

	// ================================ Helper ==================================

	// 장바구니 상품의 상품 ID
	private List<Long> findProductIdList(List<CartItemInfo> cartItems) {
		return cartItems.stream().map(CartItemInfo::getProductId).distinct().toList();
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
	private Map<Long, ProductOrderInfo> findProductMap(List<Long> productIds) {
		return productService.findProductOrderInfoMap(productIds);
	}

	// 진행 중인 타임세일 조회 (셀러가 상품 가격을 내려 할인이 아니게 된 타임세일은 제외)
	private Map<Long, TimeSaleOrderInfo> findTimeSaleMap(Map<Long, ProductOrderInfo> products) {
		return timeSaleService.findInProgressTimeSaleMap(products.keySet(), LocalDateTime.now()).values().stream()
			.filter(timeSale -> timeSale.getSalePrice() < products.get(timeSale.getProductId()).getPrice())
			.collect(Collectors.toMap(TimeSaleOrderInfo::getProductId, Function.identity()));
	}

	// 타임세일 상품은 할인가로
	private Map<Long, ProductOrderInfo> applySalePrice(Map<Long, ProductOrderInfo> products,
		Map<Long, TimeSaleOrderInfo> timeSales) {
		if (timeSales.isEmpty()) {
			return products;
		}
		Map<Long, ProductOrderInfo> result = new HashMap<>(products);
		timeSales.forEach((productId, timeSale) -> {
			ProductOrderInfo product = products.get(productId);
			result.put(productId, new ProductOrderInfo(
				product.getProductId(),
				product.getBrandId(),
				product.getBrandName(),
				product.getName(),
				timeSale.getSalePrice(),
				product.getStock(),
				product.getThumbnailUrl()));
		});
		return result;
	}

	// 상품별 주문 가능한지 검증
	private void validateOrderable(List<CartItemInfo> cartItems, Map<Long, ProductOrderInfo> products,
		Map<Long, TimeSaleOrderInfo> timeSales) {
		for (CartItemInfo cartItem : cartItems) {
			ProductOrderInfo product = products.get(cartItem.getProductId());
			if (!isOnSale(product)) {
				throw new BusinessException(OrderErrorCode.PRODUCT_NOT_ORDERABLE);
			}
			if (!hasEnoughStock(cartItem, product)) {
				throw new BusinessException(OrderErrorCode.INSUFFICIENT_STOCK);
			}
			if (!hasEnoughTimeSaleQuantity(cartItem, timeSales)) {
				throw new BusinessException(TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
			}
		}
	}

	// 주문할 수 있는지 (예외 없이 확인)
	private boolean isOrderable(CartItemInfo cartItem, ProductOrderInfo product,
		Map<Long, TimeSaleOrderInfo> timeSales) {
		return isOnSale(product) && hasEnoughStock(cartItem, product) && hasEnoughTimeSaleQuantity(cartItem, timeSales);
	}

	// 판매 중인 상품인지
	private boolean isOnSale(ProductOrderInfo product) {
		return product != null;
	}

	// 담은 수량이 재고 이하인지
	private boolean hasEnoughStock(CartItemInfo cartItem, ProductOrderInfo product) {
		return cartItem.getQuantity() <= product.getStock();
	}

	// 타임세일 상품이면 남은 한정 수량 이하인지
	private boolean hasEnoughTimeSaleQuantity(CartItemInfo cartItem, Map<Long, TimeSaleOrderInfo> timeSales) {
		TimeSaleOrderInfo timeSale = timeSales.get(cartItem.getProductId());
		return timeSale == null || timeSale.hasRemaining(cartItem.getQuantity());
	}

}
