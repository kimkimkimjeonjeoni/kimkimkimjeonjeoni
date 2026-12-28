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

import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

@ExtendWith(MockitoExtension.class)
class OrderExpirationSchedulerTest {

	@Mock
	private OrderService orderService;
	@Mock
	private OrderExpirationProcessor orderExpirationProcessor;
	@InjectMocks
	private OrderExpirationScheduler orderExpirationScheduler;

	@Test
	@DisplayName("한 주문의 만료 처리가 실패해도 나머지 주문은 계속 처리한다")
	void expireUnpaidOrders_oneFails_continues() {
		given(orderService.findExpiredOrderIdList(any(), anyInt())).willReturn(List.of(1L, 2L));
		willThrow(new IllegalStateException("실패")).given(orderExpirationProcessor).expire(1L);

		orderExpirationScheduler.expireUnpaidOrders();

		then(orderExpirationProcessor).should().expire(2L);
	}
}
