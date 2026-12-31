package com.kimkimkimjeonjeoni.domain.payment.component;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.kimkimkimjeonjeoni.common.exception.custom.AutoCancelUnrecordedException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.cart.service.CartService;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.port.PaymentGatewayInfo;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class PaymentProcessor {

	private static final String CANCEL_ORDER_EXPIRED = "결제 시간 만료로 인한 자동 취소";
	private static final String CANCEL_REMAINING = "승인 전 부분 취소된 결제의 남은 금액 자동 취소";
	private static final String CANCEL_PAYMENT_MISMATCH = "결제 금액 불일치로 인한 자동 취소";

	private final PaymentService paymentService;
	private final OrderService orderService;
	private final CartService cartService;

	@Transactional
	public PaymentConfirmResult confirm(String portonePaymentId, PaymentGatewayInfo portOnePayment) {
		// 1. 결제 조회 + 비관적 락
		Payment payment = paymentService.findPaymentForUpdate(portonePaymentId);
		Order order = orderService.findOrder(payment.getOrderId());

		// 2. 이미 승인된 결제 -> 처리 없이 성공
		if (payment.isApproved()) {
			return PaymentConfirmResult.success(PaymentConfirmResponse.of(order, payment));
		}

		// 3. PortOne에서 이미 취소된 결제 -> 실패
		if (portOnePayment.isCancelled()) {
			if (payment.isReady()) {
				payment.markFailed();
			}
			return PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_ALREADY_CANCELLED);
		}

		// 4. PortOne에서 일부만 취소된 결제 -> 남은 금액 취소
		if (portOnePayment.isPartialCancelled()) {
			if (!portOnePayment.hasRemainingAmount()) {
				// 취소할 금액을 알 수 없어 결제 이슈로 남기지 못함 -> 스케줄러가 주문을 만료하지 않고 다음 주기에 다시 확인
				throw new AutoCancelUnrecordedException(PaymentErrorCode.PAYMENT_CHECK_REQUIRED);
			}
			payment.markFailed();
			return PaymentConfirmResult.cancelRequired(PaymentErrorCode.PAYMENT_PARTIALLY_CANCELLED,
				portOnePayment.getRemainingAmount(), CANCEL_REMAINING);
		}

		// 5. PortOne 에서 결제 완료가 아님 -> 결제 실패 (돈이 나가지 않았으므로 취소 불필요)
		if (!portOnePayment.isPaid()) {
			return PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_NOT_PAID);
		}

		// 6. 통화 + 금액 검증 (취소를 다시 시도해도 오류와 취소 사유가 바뀌지 않도록 만료보다 먼저 확인)
		if (!portOnePayment.isKrw() || payment.getAmount() != portOnePayment.getAmount()) {
			payment.markFailed();
			return PaymentConfirmResult.cancelRequired(PaymentErrorCode.PAYMENT_AMOUNT_MISMATCH,
				portOnePayment.getAmount(), CANCEL_PAYMENT_MISMATCH);
		}

		// 7. 주문 만료 검증 -> 돈이 나가면 PortOne 전액 취소
		if (!payment.isReady() || !order.isPendingPayment()) {
			payment.markFailed();
			return PaymentConfirmResult.cancelRequired(PaymentErrorCode.ORDER_EXPIRED, portOnePayment.getAmount(),
				CANCEL_ORDER_EXPIRED);
		}

		// 8. 모두 통과 -> 승인 처리 (결제 PAID, 주문 PAID, 장바구니 처리)
		payment.markPaid(portOnePayment.getPaidAt(), portOnePayment.getMethod());
		order.markPaid();
		cartService.removeOrderedProductList(order.getCustomerId(), orderService.findProductIdList(order.getId()));

		return PaymentConfirmResult.success(PaymentConfirmResponse.of(order, payment));
	}
}
