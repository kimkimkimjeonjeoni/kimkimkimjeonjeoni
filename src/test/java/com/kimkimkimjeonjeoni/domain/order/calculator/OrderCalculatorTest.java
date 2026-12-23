package com.kimkimkimjeonjeoni.domain.order.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.coupon.service.CustomerCouponService;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;

@ExtendWith(MockitoExtension.class)
class OrderCalculatorTest {

	private static final Long PLATFORM_COUPON_ID = 1L;
	private static final Long SELLER_COUPON_ID = 2L;

	@Mock
	private CustomerCouponService customerCouponService;

	@InjectMocks
	private OrderCalculator orderCalculator;

	private final List<CartItemInfo> cartItems = new ArrayList<>();
	private final Map<Long, ProductOrderInfo> products = new HashMap<>();

	@Test
	@DisplayName("셀러 할인 후 0원인 상품에는 플랫폼 할인이 배분되지 않는다")
	void calculate_zeroAmountItem_getsNoPlatformDiscount() {
		addItem(10_000L, 1, null);
		addItem(10_000L, 1, null);
		addItem(5_000L, 1, SELLER_COUPON_ID);
		given(customerCouponService.calculateDiscount(SELLER_COUPON_ID, 5_000L)).willReturn(5_000L);
		given(customerCouponService.calculateDiscount(PLATFORM_COUPON_ID, 20_000L)).willReturn(3_333L);

		OrderCalculation result = orderCalculator.calculate(cartItems, products, PLATFORM_COUPON_ID);

		assertThat(result.getItems()).extracting(OrderItemCalculation::getPlatformDiscountAmount)
			.containsExactly(1_666L, 1_667L, 0L);
	}

	@Test
	@DisplayName("어떤 장바구니든 플랫폼 할인 합계가 일치하고 상품별 할인은 상품 금액을 넘지 않는다")
	void calculate_randomCarts_allocatesPlatformDiscountWithinItemAmount() {
		Random random = new Random(42); // 실패를 재현할 수 있도록 시드 고정

		for (int round = 0; round < 1_000; round++) {
			cartItems.clear();
			products.clear();
			// 1원 단위의 작은 금액과 일반 금액을 번갈아 검증
			int maxPrice = round % 2 == 0 ? 5 : 100_000;
			int itemCount = random.nextInt(1, 7);
			long totalAmount = 0;
			for (int i = 0; i < itemCount; i++) {
				long price = random.nextInt(0, maxPrice + 1);
				int quantity = random.nextInt(1, 4);
				addItem(price, quantity, null);
				totalAmount += price * quantity;
			}
			long platformDiscount = random.nextLong(0, totalAmount + 1);
			given(customerCouponService.calculateDiscount(PLATFORM_COUPON_ID, totalAmount))
				.willReturn(platformDiscount);

			OrderCalculation result = orderCalculator.calculate(cartItems, products, PLATFORM_COUPON_ID);

			assertThat(result.getTotalPlatformDiscountAmount()).as("round %d", round).isEqualTo(platformDiscount);
			assertThat(result.getItems()).as("round %d", round)
				.allSatisfy(item -> assertThat(item.getPlatformDiscountAmount()).isBetween(0L,
					item.getAmountAfterSellerDiscount()));
		}
	}

	@Test
	@DisplayName("쿠폰 할인이 상품 금액보다 크면 상품 금액까지만 할인한다")
	void calculate_discountExceedsAmount_isCapped() {
		addItem(5_000L, 1, null);
		given(customerCouponService.calculateDiscount(eq(PLATFORM_COUPON_ID), anyLong())).willReturn(10_000L);

		OrderCalculation result = orderCalculator.calculate(cartItems, products, PLATFORM_COUPON_ID);

		assertThat(result.getTotalPlatformDiscountAmount()).isEqualTo(5_000L);
		assertThat(result.getPaymentAmount()).isEqualTo(result.getDeliveryFee());
	}

	@Test
	@DisplayName("쿠폰 할인이 음수면 할인하지 않는다")
	void calculate_negativeDiscount_isTreatedAsZero() {
		addItem(5_000L, 1, SELLER_COUPON_ID);
		given(customerCouponService.calculateDiscount(anyLong(), anyLong())).willReturn(-1_000L);

		OrderCalculation result = orderCalculator.calculate(cartItems, products, PLATFORM_COUPON_ID);

		assertThat(result.getTotalDiscountAmount()).isZero();
	}

	private void addItem(long price, int quantity, Long sellerCouponId) {
		Long productId = cartItems.size() + 1L;
		CartItemInfo cartItem = mock(CartItemInfo.class);
		given(cartItem.getProductId()).willReturn(productId);
		given(cartItem.getQuantity()).willReturn(quantity);
		given(cartItem.getSellerCouponId()).willReturn(sellerCouponId);

		cartItems.add(cartItem);
		products.put(productId, new ProductOrderInfo(productId, 1L, "브랜드", "상품", price, "thumbnail.jpg"));
	}
}
