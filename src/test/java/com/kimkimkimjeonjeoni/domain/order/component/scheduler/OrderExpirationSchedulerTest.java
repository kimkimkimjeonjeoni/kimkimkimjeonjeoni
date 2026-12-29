package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.common.exception.errorcode.PaymentErrorCode;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmResult;
import com.kimkimkimjeonjeoni.domain.payment.component.PaymentConfirmer;
import com.kimkimkimjeonjeoni.domain.payment.dto.response.PaymentConfirmResponse;
import com.kimkimkimjeonjeoni.domain.payment.entity.Payment;
import com.kimkimkimjeonjeoni.domain.payment.service.PaymentService;

@ExtendWith(MockitoExtension.class)
class OrderExpirationSchedulerTest {

	@Mock
	private OrderService orderService;
	@Mock
	private PaymentService paymentService;
	@Mock
	private PaymentConfirmer paymentConfirmer;
	@Mock
	private OrderExpirationProcessor orderExpirationProcessor;
	@InjectMocks
	private OrderExpirationScheduler orderExpirationScheduler;

	@Test
	@DisplayName("한 주문의 만료 처리가 실패해도 나머지 주문은 계속 처리한다")
	void expireUnpaidOrders_oneFails_continues() {
		given(orderService.findExpiredOrderIdList(any(), anyInt())).willReturn(List.of(1L, 2L));
		given(paymentService.findPaymentByOrderId(any())).willReturn(Payment.create(1L, 1_000));
		given(paymentConfirmer.confirm(any())).willReturn(PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_NOT_PAID));
		willThrow(new IllegalStateException("실패")).given(orderExpirationProcessor).expire(1L);

		orderExpirationScheduler.expireUnpaidOrders();

		then(orderExpirationProcessor).should().expire(2L);
	}

	@Test
	@DisplayName("PortOne 에서 결제가 확인된 주문은 만료하지 않는다")
	void expireUnpaidOrders_paidAtPortOne_isNotExpired() {
		Payment payment = Payment.create(1L, 1_000);
		given(orderService.findExpiredOrderIdList(any(), anyInt())).willReturn(List.of(1L));
		given(paymentService.findPaymentByOrderId(1L)).willReturn(payment);
		given(paymentConfirmer.confirm(payment.getPortonePaymentId()))
			.willReturn(PaymentConfirmResult.success(mock(PaymentConfirmResponse.class)));

		orderExpirationScheduler.expireUnpaidOrders();

		then(orderExpirationProcessor).shouldHaveNoInteractions();
	}
}
