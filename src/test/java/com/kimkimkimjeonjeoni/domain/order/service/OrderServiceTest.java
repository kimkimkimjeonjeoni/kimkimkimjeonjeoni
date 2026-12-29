package com.kimkimkimjeonjeoni.domain.order.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private OrderItemRepository orderItemRepository;

	@InjectMocks
	private OrderService orderService;

	@Test
	@DisplayName("없는 주문이거나 다른 회원의 주문이면 ORDER_NOT_FOUND 예외가 발생한다")
	void findMyOrder_notFound_throwsOrderNotFound() {
		given(orderRepository.findByIdAndCustomerId(100L, 1L)).willReturn(Optional.empty());

		assertThatThrownBy(() -> orderService.findMyOrder(1L, 100L))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(OrderErrorCode.ORDER_NOT_FOUND);
	}
}
