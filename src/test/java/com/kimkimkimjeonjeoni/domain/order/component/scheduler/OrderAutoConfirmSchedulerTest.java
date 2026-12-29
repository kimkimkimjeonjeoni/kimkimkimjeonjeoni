package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.stream.LongStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

@ExtendWith(MockitoExtension.class)
class OrderAutoConfirmSchedulerTest {

	@Mock
	private OrderService orderService;
	@Mock
	private OrderAutoConfirmProcessor processor;

	@InjectMocks
	private OrderAutoConfirmScheduler scheduler;

	@Test
	@DisplayName("처리에 실패한 주문이 있어도 100건 이후의 주문까지 이어서 처리한다")
	void confirmDeliveredOrders_continuesPastFirstBatch() {
		List<Long> firstBatch = LongStream.rangeClosed(1, 100).boxed().toList();
		given(orderService.findAutoConfirmOrderIdList(any(), eq(0L), eq(100))).willReturn(firstBatch);
		given(orderService.findAutoConfirmOrderIdList(any(), eq(100L), eq(100))).willReturn(List.of(101L));
		willThrow(new IllegalStateException()).given(processor).confirm(eq(100L), any());

		scheduler.confirmDeliveredOrders();

		then(processor).should(times(101)).confirm(any(), any());
		then(processor).should().confirm(eq(101L), any());
	}
}
