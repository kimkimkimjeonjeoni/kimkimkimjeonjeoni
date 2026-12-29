package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.domain.coupon.service.OrderCouponService;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;
import com.kimkimkimjeonjeoni.domain.product.service.ProductStockService;
import com.kimkimkimjeonjeoni.domain.timesale.service.TimeSaleStockService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class OrderExpirationProcessor {
	private final PaymentService paymentService;
	private final OrderService orderService;
	private final ProductStockService productStockService;
	private final OrderCouponService couponService;
	private final TimeSaleStockService timeSaleStockService;

	@Transactional
	public void expire(Long orderId) {
		// 1.결제 잠금
		Payment payment = paymentService.findPaymentByOrderIdForUpdate(orderId);
		Order order = orderService.findOrder(orderId);
		// 결제에 실패한 주문도 만료 대상이므로 READY 인지가 아니라 결제가 끝났는지 확인한다
		if (!order.isPendingPayment() || payment.isPaid()) {
			return; // 이미 처리된 경우
		}

		// 2. 상태 변경
		payment.markFailed();
		order.markCancelled();
		orderService.cancelOrderItemList(orderId);

		// 3. 재고 복구
		productStockService.restoreStockList(orderService.findStockQuantities(orderId));

		// 4. 타임세일 한정 수량 복구
		timeSaleStockService.restoreList(orderService.findTimeSaleQuantities(orderId));

		// 5. 쿠폰 복구
		couponService.restoreCouponList(order.getCustomerId(), orderId);
	}
}
