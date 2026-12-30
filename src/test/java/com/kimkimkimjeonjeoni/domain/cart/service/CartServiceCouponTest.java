package com.kimkimkimjeonjeoni.domain.cart.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.request.CartItemCouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.cart.dto.response.CartItemResponse;
import com.kimkimkimjeonjeoni.domain.cart.entity.Cart;
import com.kimkimkimjeonjeoni.domain.cart.entity.CartItem;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartItemRepository;
import com.kimkimkimjeonjeoni.domain.cart.repository.CartRepository;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.seller.repository.SellerRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleProductRepository;
import com.kimkimkimjeonjeoni.domain.timesale.repository.TimeSaleRepository;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;

@ExtendWith(MockitoExtension.class)
class CartServiceCouponTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long CART_ID = 100L;
	private static final Long CART_ITEM_ID = 10L;
	private static final Long PRODUCT_ID = 1000L;
	private static final Long BRAND_ID = 1L;
	private static final Long COUPON_ID = 5L;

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
	private TimeSaleRepository timeSaleRepository;

	@Mock
	private TimeSaleProductRepository timeSaleProductRepository;

	@Mock
	private TimeSaleService timeSaleService;

	@InjectMocks
	private CartService cartService;

	private CartItem cartItem;

	@BeforeEach
	void setUp() {
		Cart cart = Cart.create(CUSTOMER_ID);
		ReflectionTestUtils.setField(cart, "id", CART_ID);
		cartItem = CartItem.create(CART_ID, PRODUCT_ID, 1);
		ReflectionTestUtils.setField(cartItem, "id", CART_ITEM_ID);

		given(cartRepository.findByCustomerIdForUpdate(CUSTOMER_ID)).willReturn(Optional.of(cart));
		given(cartItemRepository.findByIdAndCartId(CART_ITEM_ID, CART_ID)).willReturn(Optional.of(cartItem));
	}

	@Test
	@DisplayName("쿠폰 적용 성공")
	void updateCartItemCoupon_success() {
		// given
		givenProduct();
		givenCoupon(CUSTOMER_ID, BRAND_ID, 0);

		// when
		CartItemResponse response = cartService.updateCartItemCoupon(CUSTOMER_ID, CART_ITEM_ID, request(COUPON_ID));

		// then
		assertThat(response.getMemberCouponId()).isEqualTo(COUPON_ID);
	}

	@Test
	@DisplayName("쿠폰 ID가 null이면 쿠폰 해제")
	void updateCartItemCoupon_null_removesCoupon() {
		// given
		cartItem.updateCoupon(COUPON_ID);

		// when
		CartItemResponse response = cartService.updateCartItemCoupon(CUSTOMER_ID, CART_ITEM_ID, request(null));

		// then
		assertThat(response.getMemberCouponId()).isNull();
	}

	@Test
	@DisplayName("타인의 쿠폰이면 COUPON_NOT_FOUND 예외")
	void updateCartItemCoupon_notOwner_throwsException() {
		givenCoupon(2L, BRAND_ID, 0);

		assertCouponError(CouponErrorCode.COUPON_NOT_FOUND);
	}

	@Test
	@DisplayName("이미 사용한 쿠폰이면 COUPON_ALREADY_USED 예외")
	void updateCartItemCoupon_used_throwsException() {
		givenProduct();
		givenCoupon(CUSTOMER_ID, BRAND_ID, 0).use(1L, LocalDateTime.now());

		assertCouponError(CouponErrorCode.COUPON_ALREADY_USED);
	}

	@Test
	@DisplayName("다른 브랜드의 쿠폰이면 CART_COUPON_NOT_APPLICABLE 예외")
	void updateCartItemCoupon_otherBrand_throwsException() {
		givenProduct();
		givenCoupon(CUSTOMER_ID, 2L, 0);

		assertCouponError(CartErrorCode.CART_COUPON_NOT_APPLICABLE);
	}

	@Test
	@DisplayName("최소 주문 금액 미달이면 COUPON_MIN_ORDER_AMOUNT_NOT_MET 예외")
	void updateCartItemCoupon_minAmount_throwsException() {
		givenProduct();
		givenCoupon(CUSTOMER_ID, BRAND_ID, 100000);

		assertCouponError(CouponErrorCode.COUPON_MIN_ORDER_AMOUNT_NOT_MET);
	}

	@Test
	@DisplayName("다른 상품에 적용한 쿠폰이면 CART_COUPON_ALREADY_APPLIED 예외")
	void updateCartItemCoupon_alreadyApplied_throwsException() {
		givenProduct();
		givenCoupon(CUSTOMER_ID, BRAND_ID, 0);
		given(cartItemRepository.existsByCartIdAndMemberCouponIdAndIdNot(CART_ID, COUPON_ID, CART_ITEM_ID))
			.willReturn(true);

		assertCouponError(CartErrorCode.CART_COUPON_ALREADY_APPLIED);
	}

	private void assertCouponError(ErrorCode errorCode) {
		assertThatThrownBy(
			() -> cartService.updateCartItemCoupon(CUSTOMER_ID, CART_ITEM_ID, request(COUPON_ID)))
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(errorCode);
		assertThat(cartItem.getMemberCouponId()).isNull();
	}

	private CartItemCouponUpdateRequest request(Long memberCouponId) {
		CartItemCouponUpdateRequest request = new CartItemCouponUpdateRequest();
		ReflectionTestUtils.setField(request, "memberCouponId", memberCouponId);
		return request;
	}

	// 브랜드 1의 50,000원 상품
	private void givenProduct() {
		Product product = mock(Product.class);
		lenient().when(product.getBrandId()).thenReturn(BRAND_ID);
		lenient().when(product.getPrice()).thenReturn(50000L);
		given(productRepository.findApprovedProduct(PRODUCT_ID)).willReturn(Optional.of(product));
	}

	// 어제부터 내일까지 사용할 수 있는 셀러 쿠폰
	private CustomerCoupon givenCoupon(Long ownerId, Long brandId, long minOrderAmount) {
		LocalDateTime start = LocalDateTime.now().minusDays(1);
		LocalDateTime end = LocalDateTime.now().plusDays(1);
		Coupon coupon = Coupon.create(CouponIssueType.SELLER, brandId, null, "테스트 쿠폰", CouponDiscountType.AMOUNT,
			BigDecimal.valueOf(5000), null, BigDecimal.valueOf(minOrderAmount), 100, start, end, start, end, false);
		CustomerCoupon customerCoupon = CustomerCoupon.create(ownerId, coupon, start);
		given(customerCouponRepository.findById(COUPON_ID)).willReturn(Optional.of(customerCoupon));
		return customerCoupon;
	}
}
