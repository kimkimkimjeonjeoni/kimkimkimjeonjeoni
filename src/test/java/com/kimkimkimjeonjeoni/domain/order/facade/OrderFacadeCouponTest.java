package com.kimkimkimjeonjeoni.domain.order.facade;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.order.calculator.OrderCalculator;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSellerCouponRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewItemResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;

/**
 * 주문서 쿠폰 규칙 테스트
 *
 * <p> 쿠폰 검증과 금액 계산은 실제 객체를 사용하고, 조회 결과만 가짜로 만든다
 */
@ExtendWith(MockitoExtension.class)
class OrderFacadeCouponTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long BRAND_ID = 1L;
	private static final Long COUPON_ID = 10L;
	private static final long PRICE = 20_000L;
	private static final long DISCOUNT = 2_000L;

	@Mock
	private OrderService orderService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private CustomerService customerService;
	@Mock
	private CartService cartService;
	@Mock
	private CustomerProductService productService;
	@Mock
	private CustomerCouponRepository customerCouponRepository;

	private final List<CartItemInfo> cartItems = new ArrayList<>();
	private final Map<Long, ProductOrderInfo> products = new HashMap<>();
	private final Map<Long, CustomerCoupon> coupons = new HashMap<>();

	private OrderFacade orderFacade;

	@BeforeEach
	void setUp() {
		OrderCouponService couponService = new OrderCouponService(customerCouponRepository);
		// orderFacade = new OrderFacade(new OrderCalculator(couponService), orderService, paymentService,
		// 	customerService, cartService, productService, couponService);
		orderFacade = new OrderFacade(new OrderCalculator(couponService), customerService, cartService, productService,
			couponService);

		Customer customer = Customer.create("customer", "password", "회원", "customer@example.com", "010-0000-0000",
			"서울시");
		given(customerService.findCustomerOrderInfo(CUSTOMER_ID)).willReturn(CustomerOrderInfo.from(customer));
		given(cartService.findCartItemList(eq(CUSTOMER_ID), any())).willReturn(cartItems);
		given(productService.findProductOrderInfoMap(any())).willReturn(products);
		given(customerCouponRepository.findAllByCustomerIdAndCustomerCouponIds(eq(CUSTOMER_ID), anyCollection()))
			.willAnswer(invocation -> {
				Collection<Long> ids = invocation.getArgument(1);
				return ids.stream().filter(coupons::containsKey).map(coupons::get).toList();
			});
		// 할인을 계산하지 않고 끝나는 테스트에서는 호출되지 않는다
		lenient().when(customerCouponRepository.findById(any()))
			.thenAnswer(invocation -> Optional.ofNullable(coupons.get(invocation.<Long>getArgument(0))));
	}

	@Test
	@DisplayName("미리보기: 장바구니에 저장된 쿠폰이 유효하면 할인을 적용한다")
	void preview_validSavedCoupon_isApplied() {
		// given
		addCoupon(COUPON_ID, false, 0);
		addItem(1L, COUPON_ID);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getSellerCouponId)
			.containsExactly(COUPON_ID);
		assertThat(response.getTotalSellerDiscountAmount()).isEqualTo(DISCOUNT);
	}

	@Test
	@DisplayName("미리보기: 장바구니에 저장된 쿠폰이 만료됐으면 제외하고 계산한다")
	void preview_expiredSavedCoupon_isSkipped() {
		// given
		addCoupon(COUPON_ID, true, 0);
		addItem(1L, COUPON_ID);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertNoCouponApplied(response);
	}

	@Test
	@DisplayName("미리보기: 저장된 쿠폰을 다른 상품에 옮기면 옮긴 상품에만 적용한다")
	void preview_savedCouponMovedToAnotherItem_isAppliedToChosenItem() {
		// given
		addCoupon(COUPON_ID, false, 0);
		addItem(1L, COUPON_ID);
		addItem(2L, null);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID,
			previewRequest(chooseCoupon(2L, COUPON_ID)));

		// then
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getSellerCouponId)
			.containsExactly(null, COUPON_ID);
	}

	@Test
	@DisplayName("미리보기: 주문서에서 직접 고른 쿠폰이 만료됐으면 예외가 발생한다")
	void preview_expiredChosenCoupon_throws() {
		// given
		addCoupon(COUPON_ID, true, 0);
		addItem(1L, null);

		// when & then
		assertErrorCode(
			() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest(chooseCoupon(1L, COUPON_ID))),
			CouponErrorCode.COUPON_EXPIRED);
	}

	@Test
	@DisplayName("미리보기: 중복 사용이 불가능한 쿠폰을 다른 쿠폰과 함께 쓰면 예외가 발생한다")
	void preview_nonStackableCouponWithAnotherCoupon_throws() {
		// given
		Long nonStackableCouponId = 11L;
		addCoupon(COUPON_ID, false, 0);
		addCoupon(nonStackableCouponId, false, 0);
		ReflectionTestUtils.setField(coupons.get(nonStackableCouponId).getCoupon(), "stackable", false);
		addItem(1L, COUPON_ID);
		addItem(2L, nonStackableCouponId);

		// when & then
		assertErrorCode(() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest()),
			OrderErrorCode.COUPON_NOT_STACKABLE);
	}

	// ================================= Helper =======================================

	private void assertNoCouponApplied(OrderPreviewResponse response) {
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getSellerCouponId)
			.containsOnlyNulls();
		assertThat(response.getTotalSellerDiscountAmount()).isZero();
		assertThat(response.getTotalProductAmount()).isEqualTo(PRICE);
	}

	private void assertErrorCode(ThrowingCallable callable, ErrorCode errorCode) {
		assertThatThrownBy(callable)
			.isInstanceOf(BusinessException.class)
			.extracting(ex -> ((BusinessException)ex).getErrorCode())
			.isEqualTo(errorCode);
	}

	private void addItem(Long id, Long savedCouponId) {
		cartItems.add(new CartItemInfo(1L, id, id, 1, savedCouponId));
		products.put(id, new ProductOrderInfo(id, BRAND_ID, "브랜드", "상품", PRICE, 100, "thumbnail.jpg"));
	}

	private void addCoupon(Long id, boolean expired, long minOrderAmount) {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime startAt = now.minusDays(10);
		LocalDateTime endAt = expired ? now.minusDays(1) : now.plusDays(1);
		Coupon coupon = Coupon.create(CouponIssueType.SELLER, BRAND_ID, null, "셀러 쿠폰", CouponDiscountType.AMOUNT,
			BigDecimal.valueOf(DISCOUNT), null, BigDecimal.valueOf(minOrderAmount), 100, startAt, endAt, startAt,
			endAt, true);
		CustomerCoupon customerCoupon = CustomerCoupon.create(CUSTOMER_ID, coupon, startAt);
		ReflectionTestUtils.setField(customerCoupon, "id", id);
		coupons.put(id, customerCoupon);
	}

	private OrderPreviewRequest previewRequest(OrderSellerCouponRequest... sellerCoupons) {
		OrderPreviewRequest request = new OrderPreviewRequest();
		ReflectionTestUtils.setField(request, "sellerCoupons", List.of(sellerCoupons));
		return request;
	}

	private OrderSellerCouponRequest chooseCoupon(Long cartItemId, Long customerCouponId) {
		OrderSellerCouponRequest request = new OrderSellerCouponRequest();
		ReflectionTestUtils.setField(request, "cartItemId", cartItemId);
		ReflectionTestUtils.setField(request, "customerCouponId", customerCouponId);
		return request;
	}
}
