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
import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.ErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CartErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.CouponErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.ProductErrorCode;
import com.kimkimkimjeonjeoni.common.exception.errorcode.TimeSaleErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.dto.info.CartItemInfo;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.coupon.entity.Coupon;
import com.kimkimkimjeonjeoni.domain.coupon.entity.CustomerCoupon;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponDiscountType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CouponIssueType;
import com.kimkimkimjeonjeoni.domain.coupon.enums.CustomerCouponStatus;
import com.kimkimkimjeonjeoni.domain.coupon.repository.CustomerCouponRepository;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.customer.service.PurchaseService;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponOptionLoader;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponResolver;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTargetLoader;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculator;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSellerCouponUpdateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCouponOptionResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewItemResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.repository.PaymentRepository;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;
import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.repository.ProductRepository;
import com.kimkimkimjeonjeoni.domain.product.service.CustomerProductService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductStockService;
import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleService;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleStockService;

import jakarta.persistence.EntityManager;

/**
 * 주문서 쿠폰 규칙, 주문 생성 테스트
 *
 * <p> 쿠폰 검증과 금액 계산은 실제 객체를 사용하고, 조회 결과만 가짜로 만든다
 */
@ExtendWith(MockitoExtension.class)
class OrderFacadeTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long BRAND_ID = 1L;
	private static final Long COUPON_ID = 10L;
	private static final long PRICE = 20_000L;
	private static final long DISCOUNT = 2_000L;
	private static final long DELIVERY_FEE = 3_000L;
	private static final Long ORDER_ID = 100L;
	private static final UUID IDEMPOTENCY_KEY = UUID.randomUUID();

	@Mock
	private ClaimService claimService;
	@Mock
	private CustomerService customerService;
	@Mock
	private PurchaseService purchaseService;
	@Mock
	private CartService cartService;
	@Mock
	private CustomerProductService productService;
	@Mock
	private CustomerCouponRepository customerCouponRepository;
	@Mock
	private OrderRepository orderRepository;
	@Mock
	private OrderItemRepository orderItemRepository;
	@Mock
	private PaymentRepository paymentRepository;
	@Mock
	private ProductRepository productRepository;
	@Mock
	private ApplicationEventPublisher eventPublisher;
	@Mock
	private EntityManager entityManager;
	@Mock
	private TimeSaleService timeSaleService;
	@Mock
	private TimeSaleStockService timeSaleStockService;

	private final List<CartItemInfo> cartItems = new ArrayList<>();
	private final Map<Long, ProductOrderInfo> products = new HashMap<>();
	private final Map<Long, CustomerCoupon> coupons = new HashMap<>();

	private OrderFacade orderFacade;

	@BeforeEach
	void setUp() {
		OrderCouponService couponService = new OrderCouponService(customerCouponRepository);
		ReflectionTestUtils.setField(couponService, "entityManager", entityManager);
		orderFacade = new OrderFacade(claimService, new OrderService(orderRepository, orderItemRepository),
			new PaymentService(paymentRepository), new ProductStockService(productRepository, eventPublisher),
			couponService, cartService, customerService, purchaseService, timeSaleStockService,
			new OrderTargetLoader(cartService, productService, timeSaleService),
			new OrderCouponResolver(couponService), new OrderCalculator(),
			new OrderCouponOptionLoader(couponService, new OrderCouponResolver(couponService)));

		Customer customer = Customer.create("customer", "password", "회원", "customer@example.com", "010-0000-0000",
			"서울시");
		given(customerService.findCustomerOrderInfo(CUSTOMER_ID)).willReturn(CustomerOrderInfo.from(customer));
		given(cartService.findCartItemList(eq(CUSTOMER_ID), any())).willReturn(cartItems);
		given(productService.findProductOrderInfoMap(any())).willReturn(products);
		// 쿠폰을 조회하지 않고 끝나는 테스트에서는 호출되지 않는다
		lenient()
			.when(customerCouponRepository.findAllByCustomerIdAndCustomerCouponIds(eq(CUSTOMER_ID), anyCollection()))
			.thenAnswer(invocation -> {
				Collection<Long> ids = invocation.getArgument(1);
				return ids.stream().filter(coupons::containsKey).map(coupons::get).toList();
			});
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
	@DisplayName("미리보기: 쿠폰이 저장된 상품에 다른 쿠폰을 직접 고르면 고른 쿠폰만 적용한다")
	void preview_chosenCouponReplacesSavedCoupon() {
		// given
		Long chosenCouponId = 11L;
		addCoupon(COUPON_ID, false, 0);
		addCoupon(chosenCouponId, false, 0);
		addItem(1L, COUPON_ID);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID,
			previewRequest(chooseCoupon(1L, chosenCouponId)));

		// then
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getSellerCouponId)
			.containsExactly(chosenCouponId);
		assertThat(response.getTotalSellerDiscountAmount()).isEqualTo(DISCOUNT);
	}

	@Test
	@DisplayName("미리보기: 직접 고른 쿠폰이 만료됐으면 저장된 쿠폰으로 대체하지 않고 예외가 발생한다")
	void preview_expiredChosenCouponWithValidSavedCoupon_throws() {
		// given
		Long chosenCouponId = 11L;
		addCoupon(COUPON_ID, false, 0);
		addCoupon(chosenCouponId, true, 0);
		addItem(1L, COUPON_ID);

		// when & then
		assertErrorCode(
			() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest(chooseCoupon(1L, chosenCouponId))),
			CouponErrorCode.COUPON_EXPIRED);
	}

	@Test
	@DisplayName("미리보기: 중복 사용이 불가능한 쿠폰을 다른 쿠폰과 함께 직접 고르면 예외가 발생한다")
	void preview_nonStackableCouponWithAnotherCoupon_throws() {
		// given
		Long nonStackableCouponId = 11L;
		addCoupon(COUPON_ID, false, 0);
		addCoupon(nonStackableCouponId, false, 0);
		ReflectionTestUtils.setField(coupons.get(nonStackableCouponId).getCoupon(), "stackable", false);
		addItem(1L, null);
		addItem(2L, null);

		// when & then
		OrderPreviewRequest request = previewRequest(chooseCoupon(1L, COUPON_ID),
			chooseCoupon(2L, nonStackableCouponId));
		assertErrorCode(() -> orderFacade.findOrderPreview(CUSTOMER_ID, request),
			OrderErrorCode.COUPON_NOT_STACKABLE);
	}

	@Test
	@DisplayName("미리보기: 전체 주문이면 품절·판매 중지 상품을 제외하고 계산한다")
	void preview_wholeCartWithUnorderableItems_excludesThem() {
		// given
		addItem(1L, null);
		addItem(2L, null, 0);
		addItem(3L, null);
		products.remove(3L);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getCartItemId).containsExactly(1L);
		assertThat(response.getExcludedCartItemIds()).containsExactly(2L, 3L);
		assertThat(response.getTotalProductAmount()).isEqualTo(PRICE);
	}

	@Test
	@DisplayName("미리보기: 전체 주문에서 주문할 수 있는 상품이 하나도 없으면 예외가 발생한다")
	void preview_wholeCartWithNoOrderableItem_throws() {
		// given
		addItem(1L, null, 0);

		// when & then
		assertErrorCode(() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest()),
			OrderErrorCode.NO_ORDERABLE_ITEM);
	}

	@Test
	@DisplayName("미리보기: 직접 선택한 상품의 재고가 부족하면 예외가 발생한다")
	void preview_selectedItemOutOfStock_throws() {
		// given
		addItem(1L, null, 0);
		OrderPreviewRequest request = previewRequest();
		ReflectionTestUtils.setField(request, "cartItemIds", List.of(1L));

		// when & then
		assertErrorCode(() -> orderFacade.findOrderPreview(CUSTOMER_ID, request),
			OrderErrorCode.INSUFFICIENT_STOCK);
	}

	@Test
	@DisplayName("미리보기: 제외된 상품에 고른 쿠폰은 무시한다")
	void preview_couponChosenForExcludedItem_isIgnored() {
		// given
		addCoupon(COUPON_ID, false, 0);
		addItem(1L, null);
		addItem(2L, null, 0);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID,
			previewRequest(chooseCoupon(2L, COUPON_ID)));

		// then
		assertNoCouponApplied(response);
		assertThat(response.getExcludedCartItemIds()).containsExactly(2L);
	}

	@Test
	@DisplayName("미리보기: 장바구니에 없는 상품에 쿠폰을 고르면 예외가 발생한다")
	void preview_couponChosenForUnknownItem_throws() {
		// given
		addItem(1L, null);

		// when & then
		assertErrorCode(
			() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest(chooseCoupon(99L, COUPON_ID))),
			CartErrorCode.CART_ITEM_NOT_FOUND);
	}

	@Test
	@DisplayName("미리보기: 셀러 쿠폰과 플랫폼 쿠폰을 함께 적용하고 쿠폰은 한 번만 조회한다")
	void preview_sellerAndPlatformCoupons_areLoadedOnce() {
		// given
		Long platformCouponId = 12L;
		addCoupon(COUPON_ID, false, 0);
		addCoupon(11L, false, 0);
		addCoupon(platformCouponId, false, 0);
		ReflectionTestUtils.setField(coupons.get(platformCouponId).getCoupon(), "issueType", CouponIssueType.PLATFORM);
		addItem(1L, COUPON_ID);
		addItem(2L, null);
		OrderPreviewRequest request = previewRequest(chooseCoupon(2L, 11L));
		ReflectionTestUtils.setField(request, "platformCouponId", platformCouponId);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, request);

		// then
		assertThat(response.getTotalSellerDiscountAmount()).isEqualTo(DISCOUNT * 2);
		assertThat(response.getTotalPlatformDiscountAmount()).isEqualTo(DISCOUNT);
		then(customerCouponRepository).should(times(1))
			.findAllByCustomerIdAndCustomerCouponIds(eq(CUSTOMER_ID), anyCollection());
	}

	@Test
	@DisplayName("미리보기: 셀러 쿠폰을 플랫폼 쿠폰으로 쓰면 예외가 발생한다")
	void preview_sellerCouponAsPlatformCoupon_throws() {
		// given
		addCoupon(COUPON_ID, false, 0);
		addItem(1L, null);
		OrderPreviewRequest request = previewRequest();
		ReflectionTestUtils.setField(request, "platformCouponId", COUPON_ID);

		// when & then
		assertErrorCode(() -> orderFacade.findOrderPreview(CUSTOMER_ID, request),
			CouponErrorCode.COUPON_NOT_APPLICABLE);
	}

	@Test
	@DisplayName("미리보기: 본인 쿠폰이 아닌 쿠폰을 직접 고르면 예외가 발생한다")
	void preview_chosenCouponNotOwned_throws() {
		// given
		addItem(1L, null);

		// when & then
		assertErrorCode(
			() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest(chooseCoupon(1L, COUPON_ID))),
			CouponErrorCode.COUPON_NOT_FOUND);
	}

	@Test
	@DisplayName("미리보기: 저장된 쿠폰을 찾을 수 없으면 제외하고 계산한다")
	void preview_savedCouponNotFound_isSkipped() {
		// given
		addItem(1L, COUPON_ID);

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertNoCouponApplied(response);
	}

	@Test
	@DisplayName("미리보기: 고르면 플랫폼 쿠폰의 최소 주문 금액에 못 미치게 되는 셀러 쿠폰은 선택할 수 없다")
	void preview_sellerCouponBreakingPlatformMinAmount_isUnusable() {
		// given
		Long platformCouponId = 12L;
		addCoupon(COUPON_ID, false, 0);
		addCoupon(platformCouponId, false, PRICE * 2 - DISCOUNT + 1);
		ReflectionTestUtils.setField(coupons.get(platformCouponId).getCoupon(), "issueType", CouponIssueType.PLATFORM);
		given(customerCouponRepository.findAvailableList(eq(CUSTOMER_ID), any(), any()))
			.willReturn(List.copyOf(coupons.values()));
		addItem(1L, null);
		addItem(2L, null);
		OrderPreviewRequest request = previewRequest();
		ReflectionTestUtils.setField(request, "platformCouponId", platformCouponId);

		// when
		OrderPreviewResponse applied = orderFacade.findOrderPreview(CUSTOMER_ID, request);
		OrderPreviewResponse notApplied = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertThat(applied.getItems()).flatExtracting(OrderPreviewItemResponse::getSellerCouponOptions)
			.extracting(OrderCouponOptionResponse::getUnusableReason)
			.containsExactly("플랫폼 쿠폰 최소 금액 미달", "플랫폼 쿠폰 최소 금액 미달");
		assertThat(notApplied.getItems()).flatExtracting(OrderPreviewItemResponse::getSellerCouponOptions)
			.allMatch(OrderCouponOptionResponse::isUsable);
	}

	@Test
	@DisplayName("미리보기: 셀러 쿠폰 선택지는 고른 뒤 다시 적용되는 저장 쿠폰까지 반영한다")
	void preview_sellerCouponOptions_considerSavedCoupons() {
		// given : 중복 불가 쿠폰이 1번 상품에 저장돼 있음
		Long otherCouponId = 11L;
		addCoupon(COUPON_ID, false, 0);
		ReflectionTestUtils.setField(coupons.get(COUPON_ID).getCoupon(), "stackable", false);
		addCoupon(otherCouponId, false, 0);
		given(customerCouponRepository.findAvailableList(eq(CUSTOMER_ID), any(), any()))
			.willReturn(List.copyOf(coupons.values()));
		addItem(1L, COUPON_ID);
		addItem(2L, null);

		// when
		OrderPreviewResponse saved = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());
		OrderPreviewResponse moved = orderFacade.findOrderPreview(CUSTOMER_ID,
			previewRequest(chooseCoupon(2L, COUPON_ID)));
		OrderPreviewResponse cleared = orderFacade.findOrderPreview(CUSTOMER_ID,
			previewRequest(chooseCoupon(1L, null)));

		// then : 저장된 쿠폰은 2번 상품으로 옮길 수 있고, 다른 쿠폰을 고르면 저장된 쿠폰이 빠짐
		assertThat(findUsableCouponIds(saved)).containsExactlyInAnyOrder(COUPON_ID, otherCouponId);
		assertThat(findUsableCouponIds(moved)).containsExactlyInAnyOrder(COUPON_ID, otherCouponId);
		// 1번 상품의 쿠폰을 직접 해제했으면 저장된 쿠폰은 다시 적용되지 않음
		assertThat(findUsableCouponIds(cleared)).containsExactlyInAnyOrder(COUPON_ID, otherCouponId);
	}

	@Test
	@DisplayName("미리보기: 저장된 쿠폰과 함께 쓸 수 없는 플랫폼 쿠폰도 고를 수 있고, 고르면 저장된 쿠폰이 빠진다")
	void preview_platformCouponWithNonStackableSavedCoupon_dropsSavedCoupon() {
		// given
		Long platformCouponId = 12L;
		addCoupon(COUPON_ID, false, 0);
		ReflectionTestUtils.setField(coupons.get(COUPON_ID).getCoupon(), "stackable", false);
		addCoupon(platformCouponId, false, 0);
		ReflectionTestUtils.setField(coupons.get(platformCouponId).getCoupon(), "issueType", CouponIssueType.PLATFORM);
		given(customerCouponRepository.findAvailableList(eq(CUSTOMER_ID), any(), any()))
			.willReturn(List.copyOf(coupons.values()));
		addItem(1L, COUPON_ID);
		OrderPreviewRequest request = previewRequest();
		ReflectionTestUtils.setField(request, "platformCouponId", platformCouponId);

		// when
		OrderPreviewResponse before = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());
		OrderPreviewResponse after = orderFacade.findOrderPreview(CUSTOMER_ID, request);

		// then
		assertThat(before.getItems().get(0).getSellerCouponId()).isEqualTo(COUPON_ID);
		assertThat(before.getPlatformCouponOptions()).singleElement()
			.matches(OrderCouponOptionResponse::isUsable);
		assertThat(after.getPlatformCouponId()).isEqualTo(platformCouponId);
		assertThat(after.getItems().get(0).getSellerCouponId()).isNull();
	}

	@Test
	@DisplayName("미리보기: 타임세일 가격은 상품 가격보다 낮을 때만 적용한다")
	void preview_timeSalePrice_isAppliedOnlyWhenCheaper() {
		// given
		addItem(1L, null);
		addItem(2L, null);
		long salePrice = PRICE - 5_000;
		given(timeSaleService.findInProgressTimeSaleMap(any(), any())).willReturn(Map.of(
			1L, new TimeSaleOrderInfo(11L, 1L, salePrice, 10),
			2L, new TimeSaleOrderInfo(12L, 2L, PRICE + 5_000, 10)));

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getProductAmount)
			.containsExactly(salePrice, PRICE);
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::isTimeSale).containsExactly(true, false);
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getRegularAmount)
			.containsExactly(PRICE, null);
	}

	@Test
	@DisplayName("타임세일 남은 수량이 부족하면 선택 미리보기와 주문 생성에서 예외가 발생한다")
	void previewAndCreate_timeSaleQuantityNotEnough_throws() {
		// given : 남은 수량 1개, 주문 수량 2개
		addItem(1L, null, 100, 2);
		long salePrice = PRICE - 5_000;
		given(timeSaleService.findInProgressTimeSaleMap(any(), any())).willReturn(Map.of(
			1L, new TimeSaleOrderInfo(11L, 1L, salePrice, 1)));
		OrderPreviewRequest previewRequest = previewRequest();
		ReflectionTestUtils.setField(previewRequest, "cartItemIds", List.of(1L));
		OrderCreateRequest createRequest = createRequest(salePrice * 2 + DELIVERY_FEE);

		// when & then
		assertErrorCode(() -> orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest),
			TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
		assertErrorCode(() -> orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY, createRequest),
			TimeSaleErrorCode.TIME_SALE_SOLD_OUT);
		then(orderRepository).should(never()).save(any());
	}

	@Test
	@DisplayName("미리보기: 전체 주문이면 타임세일 남은 수량이 부족한 상품만 제외한다")
	void preview_wholeCartWithTimeSaleQuantityNotEnough_excludesIt() {
		// given : 1번 상품은 남은 수량 1개, 주문 수량 2개
		addItem(1L, null, 100, 2);
		addItem(2L, null);
		given(timeSaleService.findInProgressTimeSaleMap(any(), any())).willReturn(Map.of(
			1L, new TimeSaleOrderInfo(11L, 1L, PRICE - 5_000, 1)));

		// when
		OrderPreviewResponse response = orderFacade.findOrderPreview(CUSTOMER_ID, previewRequest());

		// then
		assertThat(response.getItems()).extracting(OrderPreviewItemResponse::getCartItemId).containsExactly(2L);
		assertThat(response.getExcludedCartItemIds()).containsExactly(1L);
		assertThat(response.getTotalProductAmount()).isEqualTo(PRICE);
	}

	@Test
	@DisplayName("주문 생성: 담은 수량만큼 재고를 차감하고 주문 금액으로 결제를 만든다")
	void create_decreasesStockAndCreatesPayment() {
		// given
		addItem(1L, null, 100, 2);
		addItem(2L, null, 100, 1);
		givenOrderSaved();
		givenPaymentSaved();
		given(productRepository.decreaseStock(anyLong(), anyInt())).willReturn(1);
		long paymentAmount = PRICE * 3 + DELIVERY_FEE;

		// when
		OrderCreateResponse response = orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY,
			createRequest(paymentAmount));

		// then
		assertThat(response.getOrderId()).isEqualTo(ORDER_ID);
		assertThat(response.getPaymentAmount()).isEqualTo(paymentAmount);
		then(productRepository).should().decreaseStock(1L, 2);
		then(productRepository).should().decreaseStock(2L, 1);
		then(productRepository).should(times(2)).decreaseStock(anyLong(), anyInt());
	}

	@Test
	@DisplayName("주문 생성: 재고가 부족하면 주문을 저장하지 않고 예외가 발생한다")
	void create_insufficientStock_throws() {
		// given
		addItem(1L, null, 1, 2);

		// when & then
		assertErrorCode(
			() -> orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY, createRequest(PRICE * 2 + DELIVERY_FEE)),
			OrderErrorCode.INSUFFICIENT_STOCK);
		then(orderRepository).should(never()).save(any());
		then(productRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("주문 생성: 조회한 뒤 다른 주문이 재고를 가져가면 쿠폰과 결제를 처리하지 않고 예외가 발생한다")
	void create_stockTakenAfterCheck_throws() {
		// given
		addCoupon(COUPON_ID, false, 0);
		addItem(1L, null, 1, 1);
		givenOrderSaved();
		given(productRepository.decreaseStock(1L, 1)).willReturn(0);
		given(productRepository.findApprovedIdForShare(1L)).willReturn(Optional.of(1L));
		OrderCreateRequest request = createRequest(PRICE - DISCOUNT + DELIVERY_FEE, chooseCoupon(1L, COUPON_ID));

		// when & then
		assertErrorCode(() -> orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY, request),
			ProductErrorCode.PRODUCT_OUT_OF_STOCK);
		assertThat(coupons.get(COUPON_ID).getStatus()).isEqualTo(CustomerCouponStatus.UNUSED);
		then(paymentRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("주문 생성: 적용한 쿠폰을 사용 처리한다")
	void create_withCoupon_marksCouponUsed() {
		// given
		addCoupon(COUPON_ID, false, 0);
		addItem(1L, null);
		givenOrderSaved();
		givenPaymentSaved();
		given(productRepository.decreaseStock(1L, 1)).willReturn(1);

		// when
		orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY,
			createRequest(PRICE - DISCOUNT + DELIVERY_FEE, chooseCoupon(1L, COUPON_ID)));

		// then
		assertThat(coupons.get(COUPON_ID).getStatus()).isEqualTo(CustomerCouponStatus.USED);
		assertThat(coupons.get(COUPON_ID).getOrderId()).isEqualTo(ORDER_ID);
	}

	@Test
	@DisplayName("주문 생성: 주문서에서 확인한 금액과 다르면 재고를 차감하지 않고 예외가 발생한다")
	void create_amountChanged_throws() {
		// given
		addItem(1L, null);

		// when & then
		assertErrorCode(() -> orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY, createRequest(PRICE)),
			OrderErrorCode.ORDER_AMOUNT_CHANGED);
		then(orderRepository).should(never()).save(any());
		then(productRepository).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("주문 생성: 배송 정보가 비어 있으면 회원 정보로 채운다")
	void create_blankDeliveryInfo_usesCustomerInfo() {
		// given
		addItem(1L, null);
		givenOrderSaved();
		givenPaymentSaved();
		given(productRepository.decreaseStock(1L, 1)).willReturn(1);
		OrderCreateRequest request = createRequest(PRICE + DELIVERY_FEE);
		ReflectionTestUtils.setField(request, "receiverName", "");
		ReflectionTestUtils.setField(request, "receiverPhone", "");
		ReflectionTestUtils.setField(request, "deliveryAddress", "");

		// when
		orderFacade.createOrder(CUSTOMER_ID, IDEMPOTENCY_KEY, request);

		// then
		ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
		then(orderRepository).should().save(captor.capture());
		DeliveryInfoSnapshot deliveryInfo = captor.getValue().getDeliveryInfo();
		assertThat(deliveryInfo.getReceiverName()).isEqualTo("회원");
		assertThat(deliveryInfo.getReceiverPhone()).isEqualTo("010-0000-0000");
		assertThat(deliveryInfo.getAddress()).isEqualTo("서울시");
	}

	// ================================= Helper =======================================

	// 2번 상품에 고를 수 있는 셀러 쿠폰
	private List<Long> findUsableCouponIds(OrderPreviewResponse response) {
		return response.getItems().get(1).getSellerCouponOptions().stream()
			.filter(OrderCouponOptionResponse::isUsable)
			.map(OrderCouponOptionResponse::getCustomerCouponId)
			.toList();
	}

	private void givenOrderSaved() {
		given(orderRepository.save(any(Order.class))).willAnswer(invocation -> {
			Order order = invocation.getArgument(0);
			ReflectionTestUtils.setField(order, "id", ORDER_ID);
			return order;
		});
	}

	private void givenPaymentSaved() {
		given(paymentRepository.save(any(Payment.class))).willAnswer(invocation -> invocation.getArgument(0));
	}

	private OrderCreateRequest createRequest(long expectedPaymentAmount,
		OrderSellerCouponUpdateRequest... sellerCoupons) {
		OrderCreateRequest request = new OrderCreateRequest();
		ReflectionTestUtils.setField(request, "cartItemIds",
			cartItems.stream().map(CartItemInfo::getCartItemId).toList());
		ReflectionTestUtils.setField(request, "expectedPaymentAmount", expectedPaymentAmount);
		ReflectionTestUtils.setField(request, "sellerCoupons", List.of(sellerCoupons));
		return request;
	}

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
		addItem(id, savedCouponId, 100);
	}

	private void addItem(Long id, Long savedCouponId, int stock) {
		addItem(id, savedCouponId, stock, 1);
	}

	private void addItem(Long id, Long savedCouponId, int stock, int quantity) {
		cartItems.add(new CartItemInfo(1L, id, id, quantity, savedCouponId));
		products.put(id, new ProductOrderInfo(id, BRAND_ID, "브랜드", "상품", PRICE, stock, "thumbnail.jpg"));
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

	private OrderPreviewRequest previewRequest(OrderSellerCouponUpdateRequest... sellerCoupons) {
		OrderPreviewRequest request = new OrderPreviewRequest();
		ReflectionTestUtils.setField(request, "sellerCoupons", List.of(sellerCoupons));
		return request;
	}

	private OrderSellerCouponUpdateRequest chooseCoupon(Long cartItemId, Long customerCouponId) {
		OrderSellerCouponUpdateRequest request = new OrderSellerCouponUpdateRequest();
		ReflectionTestUtils.setField(request, "cartItemId", cartItemId);
		ReflectionTestUtils.setField(request, "customerCouponId", customerCouponId);
		return request;
	}
}
