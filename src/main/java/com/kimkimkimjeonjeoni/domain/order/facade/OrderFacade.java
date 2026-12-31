package com.kimkimkimjeonjeoni.domain.order.facade;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.common.response.PageResponse;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.customer.dto.info.CustomerOrderInfo;
import com.kimkimkimjeonjeoni.domain.customer.service.CustomerService;
import com.kimkimkimjeonjeoni.domain.customer.service.PurchaseService;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponOptionLoader;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponOptions;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCouponResolver;
import com.kimkimkimjeonjeoni.domain.order.component.OrderCoupons;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTarget;
import com.kimkimkimjeonjeoni.domain.order.component.OrderTargetLoader;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculation;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderCalculator;
import com.kimkimkimjeonjeoni.domain.order.component.calculator.OrderItemCalculation;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderCreateRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderPreviewRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderCreateResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderDetailResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderItemConfirmResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderListResponse;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderPreviewResponse;
import com.kimkimkimjeonjeoni.domain.order.entity.DeliveryInfoSnapshot;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductStockService;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleStockService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderFacade {

	private final ClaimService claimService;
	private final OrderService orderService;
	private final PaymentService paymentService;
	private final ProductStockService productStockService;
	private final OrderCouponService couponService;
	private final CartService cartService;
	private final CustomerService customerService;
	private final PurchaseService purchaseService;
	private final TimeSaleStockService timeSaleStockService;
	private final OrderTargetLoader orderTargetLoader;
	private final OrderCouponResolver orderCouponResolver;
	private final OrderCalculator orderCalculator;
	private final OrderCouponOptionLoader orderCouponOptionLoader;

	// 기능 : 주문 생성
	@Transactional(isolation = Isolation.READ_COMMITTED)
	public OrderCreateResponse createOrder(Long customerId, UUID idempotencyKey, OrderCreateRequest request) {

		// 0. 중복 요청이면 이미 만든 주문을 그대로 반환
		cartService.lockCart(customerId);
		String requestHash = request.createHash();
		Optional<OrderCreateResponse> duplicate = findDuplicateResponse(customerId, idempotencyKey, requestHash);
		if (duplicate.isPresent()) {
			return duplicate.get();
		}

		// 1. 회원 확인
		CustomerOrderInfo customer = customerService.findCustomerOrderInfo(customerId);

		// 2. 배송 정보 스냅샷
		DeliveryInfoSnapshot deliveryInfo = createDeliveryInfo(request, customer);

		// 3. 주문 대상
		OrderTarget target = orderTargetLoader.loadForOrder(customerId, request.getCartItemIds());

		// 4. 쿠폰 검증
		OrderCoupons coupons = orderCouponResolver.resolve(customerId, target, request.getSellerCoupons(),
			request.getPlatformCouponId());

		// 5. 금액 계산
		OrderCalculation calculation = orderCalculator.calculate(target, coupons);
		if (calculation.getPaymentAmount() != request.getExpectedPaymentAmount()) {
			throw new BusinessException(OrderErrorCode.ORDER_AMOUNT_CHANGED);
		}

		// 6. 주문 + 주문 상품 저장
		Order order = orderService.createOrder(customerId, deliveryInfo, calculation, idempotencyKey.toString(),
			requestHash);
		orderService.createOrderItemList(order.getId(), calculation.getItems());

		// 7. 재고 차감
		productStockService.decreaseStockList(toStockQuantities(calculation.getItems()));

		// 8. 타임세일 한정 수량 차감
		timeSaleStockService.deductList(toTimeSaleQuantities(calculation.getItems()));

		// 9. 쿠폰 사용 처리
		couponService.useCouponList(customerId, coupons.getCouponIds(), order.getId());

		// 10. 결제 생성
		Payment payment = paymentService.createPayment(order.getId(), order.getPaymentAmount());

		return OrderCreateResponse.of(order, payment);
	}

	// 기능 : 주문서 미리보기 (계산만 하고 아무것도 저장하지 않음)
	public OrderPreviewResponse findOrderPreview(Long customerId, OrderPreviewRequest request) {
		// 1. 회원 조회
		CustomerOrderInfo customer = customerService.findCustomerOrderInfo(customerId);

		// 2. 주문 대상 (전체 주문이면 주문할 수 없는 상품 제외)
		OrderTarget target = orderTargetLoader.loadForPreview(customerId, request.getCartItemIds());

		// 3. 쿠폰 검증
		OrderCoupons coupons = orderCouponResolver.resolve(customerId, target,
			request.getSellerCoupons(), request.getPlatformCouponId());

		// 4. 금액 계산
		OrderCalculation calculation = orderCalculator.calculate(target, coupons);

		// 5. 쿠폰 선택지
		OrderCouponOptions couponOptions = orderCouponOptionLoader.load(customerId, target,
			request.getSellerCoupons(), calculation);

		return OrderPreviewResponse.of(calculation, customer, target, couponOptions);
	}

	// 기능 : 주문 목록 조회
	public PageResponse<OrderListResponse> findOrderList(Long customerId, OrderSearchRequest request) {
		return PageResponse.from(orderService.findOrderList(customerId, request));
	}

	// 기능 : 주문 상세 조회
	public OrderDetailResponse findOrder(Long customerId, Long orderId) {
		Order order = orderService.findMyOrder(customerId, orderId);
		List<OrderItem> orderItems = orderService.findOrderItemList(order.getId());
		Payment payment = paymentService.findPaymentByOrderId(order.getId());

		// 진행 중인 클레임이 있는 상품
		Set<Long> activeClaimOrderItemIds = claimService.findActiveClaimOrderItemIds(
			orderItems.stream().map(OrderItem::getId).toList());

		return OrderDetailResponse.of(order, orderItems, payment, activeClaimOrderItemIds, LocalDateTime.now());
	}

	// 기능 : 주문 상품 확정
	@Transactional
	public OrderItemConfirmResponse confirmOrderItem(Long customerId, Long orderId, Long orderItemId) {

		// 1. 본인 주문 잠금
		Order order = orderService.findMyOrderForUpdate(customerId, orderId);

		// 2. 주문 상품 조회
		OrderItem orderItem = orderService.findOrderItem(order.getId(), orderItemId);

		// 3. 클레임 검증
		if (claimService.hasActiveClaim(orderItem.getId())) {
			throw new BusinessException(OrderErrorCode.ORDER_ITEM_HAS_ACTIVE_CLAIM);
		}

		// 4. 주문 상품 확정
		orderItem.confirm(LocalDateTime.now());

		// + 회원 구매 실적 반영 (환불된 금액 제외)
		purchaseService.addPurchase(customerId, order.getId(), orderItem.getId(), orderItem.getRefundableAmount());

		// 5. 모든 주문 상품이 COMPLETED ->주문 완료
		if (orderService.allOrderItemFinished(order.getId())) {
			order.markCompleted();
		}

		return OrderItemConfirmResponse.from(orderItem);
	}

	// ================================= Helper =========================================

	// 같은 멱등성 키로 이미 만든 주문의 응답
	private Optional<OrderCreateResponse> findDuplicateResponse(Long customerId, UUID idempotencyKey,
		String requestHash) {
		Optional<Order> order = orderService.findDuplicateOrder(customerId, idempotencyKey.toString(), requestHash);
		if (order.isEmpty()) {
			return Optional.empty();
		}

		Payment payment = paymentService.findPaymentByOrderIdForUpdate(order.get().getId());
		if (!payment.isReady()) {
			throw new BusinessException(OrderErrorCode.ORDER_ALREADY_PROCESSED); // 이미 결제됐거나 만료된 주문
		}
		return Optional.of(OrderCreateResponse.of(order.get(), payment));
	}

	// 상품별 차감 수량 : Map<상품 ID, 수량>
	private Map<Long, Integer> toStockQuantities(List<OrderItemCalculation> items) {
		return items.stream().collect(Collectors.toMap(
			item -> item.getProduct().getProductId(), OrderItemCalculation::getQuantity, Math::addExact));
	}

	// 배송 정보 생성 (입력하지 않은 항목은 회원 정보로 채움)
	private DeliveryInfoSnapshot createDeliveryInfo(OrderCreateRequest request, CustomerOrderInfo customer) {
		String receiverName = request.getReceiverName();
		String receiverPhone = request.getReceiverPhone();
		String deliveryAddress = request.getDeliveryAddress();

		if (receiverName == null || receiverName.isBlank()) {
			receiverName = customer.getNickname();
		}
		if (receiverPhone == null || receiverPhone.isBlank()) {
			receiverPhone = customer.getPhone();
		}
		if (deliveryAddress == null || deliveryAddress.isBlank()) {
			deliveryAddress = customer.getAddress();
		}

		// 입력도 없고 회원 주소도 없음
		if (deliveryAddress == null || deliveryAddress.isBlank()) {
			throw new BusinessException(OrderErrorCode.DELIVERY_ADDRESS_REQUIRED);
		}

		return DeliveryInfoSnapshot.of(receiverName, receiverPhone, deliveryAddress, request.getDeliveryRequest());
	}

	// 타임세일 상품별 수량 : Map<타임세일 상품 ID, 수량>
	private Map<Long, Integer> toTimeSaleQuantities(List<OrderItemCalculation> items) {
		return items.stream()
			.filter(item -> item.getTimeSaleProductId() != null)
			.collect(Collectors.toMap(OrderItemCalculation::getTimeSaleProductId, OrderItemCalculation::getQuantity,
				Math::addExact));
	}
}
