package com.kimkimkimjeonjeoni.domain.cart.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartResponse;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;

@ExtendWith(MockitoExtension.class)
class CartServiceDiscountTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long CART_ID = 10L;
	private static final Long PRODUCT_ID = 100L;
	private static final Long SELLER_ID = 200L;
	private static final Long MEMBER_COUPON_ID = 300L;
	private static final long TOTAL_PRICE = 150_000L; // 50,000원 x 3개
	private static final long DISCOUNT_AMOUNT = 15_000L;

	@Mock
	private CartRepository cartRepository;
	@Mock
	private CartItemRepository cartItemRepository;
	@Mock
	private ProductRepository productRepository;
	@Mock
	private CustomerCouponRepository customerCouponRepository;
	@Mock
	private SellerRepository sellerRepository;

	@InjectMocks
	private CartService cartService;

	@Test
	@DisplayName("가격 x 수량을 기준으로 쿠폰 할인 금액을 계산한다")
	void findCart_appliesDiscount() {
		givenCart(10, MEMBER_COUPON_ID);
		givenCoupon(CustomerCouponStatus.UNUSED, LocalDateTime.now().plusDays(1), true);

		assertPrice(cartService.findCart(CUSTOMER_ID), TOTAL_PRICE, DISCOUNT_AMOUNT);
	}

	@Test
	@DisplayName("쿠폰을 적용하지 않으면 할인 금액은 0원이다")
	void findCart_withoutCoupon() {
		givenCart(10, null);

		assertPrice(cartService.findCart(CUSTOMER_ID), TOTAL_PRICE, 0);
	}

	@Test
	@DisplayName("최소 주문 금액을 채우지 못하면 할인 금액은 0원이다")
	void findCart_minOrderAmountNotMet() {
		givenCart(10, MEMBER_COUPON_ID);
		givenCoupon(CustomerCouponStatus.UNUSED, LocalDateTime.now().plusDays(1), false);

		assertPrice(cartService.findCart(CUSTOMER_ID), TOTAL_PRICE, 0);
	}

	@Test
	@DisplayName("이미 사용한 쿠폰이면 할인 금액은 0원이다")
	void findCart_usedCoupon() {
		givenCart(10, MEMBER_COUPON_ID);
		givenCoupon(CustomerCouponStatus.USED, LocalDateTime.now().plusDays(1), true);

		assertPrice(cartService.findCart(CUSTOMER_ID), TOTAL_PRICE, 0);
	}

	@Test
	@DisplayName("만료된 쿠폰이면 할인 금액은 0원이다")
	void findCart_expiredCoupon() {
		givenCart(10, MEMBER_COUPON_ID);
		givenCoupon(CustomerCouponStatus.UNUSED, LocalDateTime.now().minusDays(1), true);

		assertPrice(cartService.findCart(CUSTOMER_ID), TOTAL_PRICE, 0);
	}

	@Test
	@DisplayName("재고가 부족한 상품은 총금액과 할인 금액에서 제외한다")
	void findCart_stockNotEnough() {
		givenCart(2, MEMBER_COUPON_ID);
		givenCoupon(CustomerCouponStatus.UNUSED, LocalDateTime.now().plusDays(1), true);

		assertPrice(cartService.findCart(CUSTOMER_ID), 0, 0);
	}

	// 50,000원짜리 상품 3개가 담긴 장바구니
	private void givenCart(int stock, Long memberCouponId) {
		Cart cart = mock(Cart.class);
		lenient().when(cart.getId()).thenReturn(CART_ID);

		CartItem cartItem = CartItem.create(CART_ID, PRODUCT_ID, 3);
		cartItem.updateCoupon(memberCouponId);

		Product product = mock(Product.class);
		lenient().when(product.getId()).thenReturn(PRODUCT_ID);
		lenient().when(product.getSellerId()).thenReturn(SELLER_ID);
		lenient().when(product.getPrice()).thenReturn(50_000L);
		lenient().when(product.getStock()).thenReturn(stock);
		lenient().when(product.getStatus()).thenReturn(ProductStatus.APPROVED);

		Seller seller = mock(Seller.class);
		lenient().when(seller.getId()).thenReturn(SELLER_ID);

		lenient().when(cartRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(Optional.of(cart));
		lenient().when(cartItemRepository.findAllByCartIdOrderByIdDesc(CART_ID)).thenReturn(List.of(cartItem));
		lenient().when(productRepository.findAllById(List.of(PRODUCT_ID))).thenReturn(List.of(product));
		lenient().when(sellerRepository.findAllById(List.of(SELLER_ID))).thenReturn(List.of(seller));
	}

	private void givenCoupon(CustomerCouponStatus status, LocalDateTime expiresAt, boolean minOrderAmountMet) {
		Coupon coupon = mock(Coupon.class);
		lenient().when(coupon.getValidStartAt()).thenReturn(LocalDateTime.now().minusDays(10));
		lenient().when(coupon.isMinOrderAmountMet(TOTAL_PRICE)).thenReturn(minOrderAmountMet);
		lenient().when(coupon.calculateDiscount(TOTAL_PRICE)).thenReturn(DISCOUNT_AMOUNT);

		CustomerCoupon customerCoupon = mock(CustomerCoupon.class);
		lenient().when(customerCoupon.getId()).thenReturn(MEMBER_COUPON_ID);
		lenient().when(customerCoupon.getCoupon()).thenReturn(coupon);
		lenient().when(customerCoupon.getStatus()).thenReturn(status);
		lenient().when(customerCoupon.getExpiresAt()).thenReturn(expiresAt);

		lenient().when(customerCouponRepository
			.findAllByCustomerIdAndCustomerCouponIds(CUSTOMER_ID, List.of(MEMBER_COUPON_ID)))
			.thenReturn(List.of(customerCoupon));
	}

	private void assertPrice(CartResponse response, long totalPrice, long discountAmount) {
		assertThat(response.getTotalPrice()).isEqualTo(totalPrice);
		assertThat(response.getItems().get(0).getDiscountAmount()).isEqualTo(discountAmount);
		assertThat(response.getTotalDiscountAmount()).isEqualTo(discountAmount);
		assertThat(response.getExpectedPrice()).isEqualTo(totalPrice - discountAmount);
	}
}
