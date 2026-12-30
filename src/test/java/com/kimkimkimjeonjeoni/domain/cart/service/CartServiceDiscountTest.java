package com.kimkimkimjeonjeoni.domain.cart.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;
import com.kimkimkimjeonjeoni.domain.brand.repository.BrandRepository;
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
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;

@ExtendWith(MockitoExtension.class)
class CartServiceDiscountTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long CART_ID = 10L;
	private static final Long PRODUCT_ID = 100L;
	private static final Long SELLER_ID = 200L;
	private static final Long MEMBER_COUPON_ID = 300L;
	private static final Long BRAND_ID = 400L;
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
	@Mock
	private BrandRepository brandRepository;
	@Mock
	private TimeSaleRepository timeSaleRepository;
	@Mock
	private TimeSaleProductRepository timeSaleProductRepository;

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

	@Test
	@DisplayName("삭제된 브랜드의 상품은 구매할 수 없고 총금액에서 제외한다")
	void findCart_deletedBrand() {
		givenCart(10, MEMBER_COUPON_ID);
		givenCoupon(CustomerCouponStatus.UNUSED, LocalDateTime.now().plusDays(1), true);
		givenBrand(true);

		CartResponse response = cartService.findCart(CUSTOMER_ID);

		assertThat(response.getItems().get(0).isOnSale()).isFalse();
		assertThat(response.getItems().get(0).isAvailable()).isFalse();
		assertPrice(response, 0, 0);
	}

	@Test
	@DisplayName("중복 불가 쿠폰이 다른 쿠폰과 함께 있으면 충돌로 표시한다")
	void findCart_couponConflict() {
		givenTwoCoupons(false);

		assertThat(cartService.findCart(CUSTOMER_ID).isCouponConflict()).isTrue();
	}

	@Test
	@DisplayName("쿠폰이 모두 중복 가능하면 충돌이 아니다")
	void findCart_stackableCoupons() {
		givenTwoCoupons(true);

		assertThat(cartService.findCart(CUSTOMER_ID).isCouponConflict()).isFalse();
	}

	// 50,000원짜리 상품 3개가 담긴 장바구니
	private void givenCart(int stock, Long memberCouponId) {
		CartItem cartItem = CartItem.create(CART_ID, PRODUCT_ID, 3);
		cartItem.updateCoupon(memberCouponId);

		givenCartItems(List.of(cartItem), List.of(mockProduct(PRODUCT_ID, stock)));
	}

	// 서로 다른 상품 2개에 쿠폰을 1장씩 적용한 장바구니
	private void givenTwoCoupons(boolean secondStackable) {
		CartItem first = CartItem.create(CART_ID, 100L, 3);
		first.updateCoupon(300L);
		CartItem second = CartItem.create(CART_ID, 101L, 3);
		second.updateCoupon(301L);

		givenCartItems(List.of(first, second), List.of(mockProduct(100L, 10), mockProduct(101L, 10)));

		LocalDateTime expiresAt = LocalDateTime.now().plusDays(1);
		List<CustomerCoupon> coupons = List.of(
			mockCoupon(300L, CustomerCouponStatus.UNUSED, expiresAt, true, true),
			mockCoupon(301L, CustomerCouponStatus.UNUSED, expiresAt, true, secondStackable));
		lenient().when(customerCouponRepository
			.findAllByCustomerIdAndCustomerCouponIds(CUSTOMER_ID, List.of(300L, 301L)))
			.thenReturn(coupons);
	}

	private void givenCartItems(List<CartItem> cartItems, List<Product> products) {
		Cart cart = mock(Cart.class);
		lenient().when(cart.getId()).thenReturn(CART_ID);
		Seller seller = mock(Seller.class);
		lenient().when(seller.getId()).thenReturn(SELLER_ID);
		List<Long> productIds = cartItems.stream().map(CartItem::getProductId).toList();

		lenient().when(cartRepository.findByCustomerId(CUSTOMER_ID)).thenReturn(Optional.of(cart));
		lenient().when(cartItemRepository.findAllByCartIdOrderByIdDesc(CART_ID)).thenReturn(cartItems);
		lenient().when(productRepository.findAllById(productIds)).thenReturn(products);
		lenient().when(sellerRepository.findAllById(List.of(SELLER_ID))).thenReturn(List.of(seller));
		givenBrand(false);
	}

	private void givenBrand(boolean deleted) {
		Brand brand = mock(Brand.class);
		lenient().when(brand.getId()).thenReturn(BRAND_ID);
		lenient().when(brand.isDeleted()).thenReturn(deleted);
		lenient().when(brandRepository.findAllById(List.of(BRAND_ID))).thenReturn(List.of(brand));
	}

	private void givenCoupon(CustomerCouponStatus status, LocalDateTime expiresAt, boolean minOrderAmountMet) {
		CustomerCoupon customerCoupon = mockCoupon(MEMBER_COUPON_ID, status, expiresAt, minOrderAmountMet, true);
		lenient().when(customerCouponRepository
			.findAllByCustomerIdAndCustomerCouponIds(CUSTOMER_ID, List.of(MEMBER_COUPON_ID)))
			.thenReturn(List.of(customerCoupon));
	}

	private Product mockProduct(Long id, int stock) {
		Product product = mock(Product.class);
		lenient().when(product.getId()).thenReturn(id);
		lenient().when(product.getSellerId()).thenReturn(SELLER_ID);
		lenient().when(product.getBrandId()).thenReturn(BRAND_ID);
		lenient().when(product.getPrice()).thenReturn(50_000L);
		lenient().when(product.getStock()).thenReturn(stock);
		lenient().when(product.getStatus()).thenReturn(ProductStatus.APPROVED);
		return product;
	}

	private CustomerCoupon mockCoupon(Long id, CustomerCouponStatus status, LocalDateTime expiresAt,
		boolean minOrderAmountMet, boolean stackable) {
		Coupon coupon = mock(Coupon.class);
		lenient().when(coupon.getValidStartAt()).thenReturn(LocalDateTime.now().minusDays(10));
		lenient().when(coupon.isMinOrderAmountMet(TOTAL_PRICE)).thenReturn(minOrderAmountMet);
		lenient().when(coupon.calculateDiscount(TOTAL_PRICE)).thenReturn(DISCOUNT_AMOUNT);
		lenient().when(coupon.isStackable()).thenReturn(stackable);

		CustomerCoupon customerCoupon = mock(CustomerCoupon.class);
		lenient().when(customerCoupon.getId()).thenReturn(id);
		lenient().when(customerCoupon.getCoupon()).thenReturn(coupon);
		lenient().when(customerCoupon.getStatus()).thenReturn(status);
		lenient().when(customerCoupon.getExpiresAt()).thenReturn(expiresAt);
		return customerCoupon;
	}

	private void assertPrice(CartResponse response, long totalPrice, long discountAmount) {
		assertThat(response.getTotalPrice()).isEqualTo(totalPrice);
		assertThat(response.getItems().get(0).getDiscountAmount()).isEqualTo(discountAmount);
		assertThat(response.getTotalDiscountAmount()).isEqualTo(discountAmount);
		assertThat(response.getExpectedPrice()).isEqualTo(totalPrice - discountAmount);
	}

	@Test
	@DisplayName("타임세일 중이면 세일가로 총금액을 계산한다")
	void findCart_timeSale() {
		givenCart(10, null);
		givenTimeSale(30_000, 5, 0);

		CartResponse response = cartService.findCart(CUSTOMER_ID);

		assertThat(response.getItems().get(0).isTimeSale()).isTrue();
		assertThat(response.getItems().get(0).getRegularPrice()).isEqualTo(50_000L);
		assertPrice(response, 90_000L, 0);
	}

	@Test
	@DisplayName("타임세일 남은 수량이 부족하면 구매할 수 없다")
	void findCart_timeSaleSoldOut() {
		givenCart(10, null);
		givenTimeSale(30_000, 5, 3);

		CartResponse response = cartService.findCart(CUSTOMER_ID);

		assertThat(response.getItems().get(0).isAvailable()).isFalse();
		assertPrice(response, 0, 0);
	}

	@Test
	@DisplayName("세일가가 정가보다 싸지 않으면 정가를 적용한다")
	void findCart_timeSaleNotCheaper() {
		givenCart(10, null);
		givenTimeSale(60_000, 5, 0);

		CartResponse response = cartService.findCart(CUSTOMER_ID);

		assertThat(response.getItems().get(0).isTimeSale()).isFalse();
		assertPrice(response, TOTAL_PRICE, 0);
	}

	private void givenTimeSale(int salePrice, int limitQuantity, int soldQuantity) {
		TimeSale timeSale = mock(TimeSale.class);
		lenient().when(timeSale.getId()).thenReturn(500L);
		TimeSaleProduct timeSaleProduct = mock(TimeSaleProduct.class);
		lenient().when(timeSaleProduct.getProductId()).thenReturn(PRODUCT_ID);
		lenient().when(timeSaleProduct.getSalePrice()).thenReturn(salePrice);
		lenient().when(timeSaleProduct.getLimitQuantity()).thenReturn(limitQuantity);
		lenient().when(timeSaleProduct.getSoldQuantity()).thenReturn(soldQuantity);

		lenient().when(timeSaleRepository.findAllByStartAtLessThanEqualAndEndAtGreaterThanEqual(any(), any()))
			.thenReturn(List.of(timeSale));
		lenient().when(timeSaleProductRepository.findAllByTimeSaleIdIn(List.of(500L)))
			.thenReturn(List.of(timeSaleProduct));
	}
}
