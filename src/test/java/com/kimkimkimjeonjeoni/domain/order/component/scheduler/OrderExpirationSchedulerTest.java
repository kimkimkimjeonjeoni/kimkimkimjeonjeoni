package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.Duration;
import java.util.List;
import java.util.stream.LongStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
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
		given(orderService.findExpiredOrderIdList(any(), anyLong(), anyInt())).willReturn(List.of(1L, 2L));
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
		given(orderService.findExpiredOrderIdList(any(), anyLong(), anyInt())).willReturn(List.of(1L));
		given(paymentService.findPaymentByOrderId(1L)).willReturn(payment);
		given(paymentConfirmer.confirm(payment.getPortonePaymentId()))
			.willReturn(PaymentConfirmResult.success(mock(PaymentConfirmResponse.class)));

		orderExpirationScheduler.expireUnpaidOrders();

		then(orderExpirationProcessor).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("첫 배치에 실패한 주문이 있어도 마지막 주문 ID 다음부터 이어서 만료한다")
	void expireUnpaidOrders_fullBatch_continuesAfterLastId() {
		List<Long> firstBatch = LongStream.rangeClosed(1, 100).boxed().toList();
		given(orderService.findExpiredOrderIdList(any(), eq(0L), eq(100))).willReturn(firstBatch);
		given(orderService.findExpiredOrderIdList(any(), eq(100L), eq(100))).willReturn(List.of(101L));
		given(paymentService.findPaymentByOrderId(any())).willReturn(Payment.create(1L, 1_000));
		given(paymentConfirmer.confirm(any())).willReturn(PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_NOT_PAID));
		// 나머지 주문은 정상 처리되도록 strict stubbing 인자 검사를 끈다
		lenient().doThrow(new IllegalStateException("실패")).when(orderExpirationProcessor).expire(100L);

		orderExpirationScheduler.expireUnpaidOrders();

		then(orderExpirationProcessor).should().expire(101L);
		then(orderService).should(times(2)).findExpiredOrderIdList(any(), anyLong(), anyInt());
	}

	@Test
	@DisplayName("PortOne 장애가 5번 이어지면 이번 만료 주기를 멈춘다")
	void expireUnpaidOrders_fiveGatewayErrors_stops() {
		given(orderService.findExpiredOrderIdList(any(), anyLong(), anyInt()))
			.willReturn(List.of(1L, 2L, 3L, 4L, 5L, 6L));
		given(paymentService.findPaymentByOrderId(any())).willReturn(Payment.create(1L, 1_000));
		given(paymentConfirmer.confirm(any()))
			.willThrow(new BusinessException(PaymentErrorCode.PAYMENT_GATEWAY_ERROR));

		orderExpirationScheduler.expireUnpaidOrders();

		then(paymentConfirmer).should(times(5)).confirm(any());
		then(orderExpirationProcessor).shouldHaveNoInteractions();
	}

	@Test
	@DisplayName("PortOne 실패로 멈추면 다음 주기는 멈춘 주문 다음부터, 끝까지 처리한 뒤에는 다시 처음부터 조회한다")
	void expireUnpaidOrders_afterStop_resumesThenRestarts() {
		given(orderService.findExpiredOrderIdList(any(), eq(5L), anyInt())).willReturn(List.of(6L));
		given(orderService.findExpiredOrderIdList(any(), eq(0L), anyInt()))
			.willReturn(List.of(1L, 2L, 3L, 4L, 5L, 6L), List.of(1L));
		BusinessException gatewayError = new BusinessException(PaymentErrorCode.PAYMENT_GATEWAY_ERROR);
		given(paymentService.findPaymentByOrderId(any())).willReturn(Payment.create(1L, 1_000));
		given(paymentConfirmer.confirm(any()))
			.willThrow(gatewayError, gatewayError, gatewayError, gatewayError, gatewayError)
			.willReturn(PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_NOT_PAID));

		orderExpirationScheduler.expireUnpaidOrders();
		then(orderExpirationProcessor).shouldHaveNoInteractions();

		orderExpirationScheduler.expireUnpaidOrders();
		then(orderExpirationProcessor).should().expire(6L);
		then(orderExpirationProcessor).shouldHaveNoMoreInteractions();

		orderExpirationScheduler.expireUnpaidOrders();
		then(orderExpirationProcessor).should().expire(1L);
	}

	@Test
	@DisplayName("최대 실행 시간을 넘기면 멈추고 다음 주기에 이어서 처리한다")
	void expireUnpaidOrders_overMaxRunTime_stopsAndResumes() {
		ReflectionTestUtils.setField(orderExpirationScheduler, "maxRunTime", Duration.ZERO);
		// 먼저 만든 0L 응답이 소비되지 않도록 1L 을 먼저 설정한다
		given(orderService.findExpiredOrderIdList(any(), eq(1L), anyInt())).willReturn(List.of(2L));
		given(orderService.findExpiredOrderIdList(any(), eq(0L), anyInt())).willReturn(List.of(1L, 2L));
		given(paymentService.findPaymentByOrderId(any())).willReturn(Payment.create(1L, 1_000));
		given(paymentConfirmer.confirm(any())).willReturn(PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_NOT_PAID));

		orderExpirationScheduler.expireUnpaidOrders();
		then(orderExpirationProcessor).should().expire(1L);
		then(orderExpirationProcessor).shouldHaveNoMoreInteractions();

		orderExpirationScheduler.expireUnpaidOrders();
		then(orderExpirationProcessor).should().expire(2L);
	}

	@Test
	@DisplayName("PortOne 장애가 아닌 실패는 5번 이어져도 다음 주문을 계속 처리한다")
	void expireUnpaidOrders_fiveOtherErrors_continues() {
		given(orderService.findExpiredOrderIdList(any(), anyLong(), anyInt()))
			.willReturn(List.of(1L, 2L, 3L, 4L, 5L, 6L));
		given(paymentService.findPaymentByOrderId(any())).willReturn(Payment.create(1L, 1_000));
		given(paymentConfirmer.confirm(any())).willReturn(PaymentConfirmResult.fail(PaymentErrorCode.PAYMENT_NOT_PAID));
		willThrow(new IllegalStateException("실패")).given(orderExpirationProcessor).expire(longThat(id -> id <= 5));

		orderExpirationScheduler.expireUnpaidOrders();

		then(orderExpirationProcessor).should().expire(6L);
	}
}
