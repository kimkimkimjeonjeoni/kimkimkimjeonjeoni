package com.kimkimkimjeonjeoni.domain.order.dto.response;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;

class OrderDetailItemResponseTest {

	@Test
	@DisplayName("주문 접수 상품은 결제된 주문이고 남은 수량이 있을 때만 취소할 수 있다고 표시한다")
	void of_cancellable_onlyWhenPaidAndRemaining() {
		LocalDateTime now = LocalDateTime.now();
		OrderItem item = BeanUtils.instantiateClass(OrderItem.class);
		ReflectionTestUtils.setField(item, "status", OrderItemStatus.ORDERED);
		ReflectionTestUtils.setField(item, "quantity", 1);
		ReflectionTestUtils.setField(item, "product", BeanUtils.instantiateClass(ProductSnapshot.class));

		assertThat(OrderDetailItemResponse.of(item, order(OrderStatus.PENDING_PAYMENT), false, now).isCancellable())
			.isFalse();
		assertThat(OrderDetailItemResponse.of(item, order(OrderStatus.PAID), false, now).isCancellable()).isTrue();

		ReflectionTestUtils.setField(item, "refundedQuantity", 1);
		assertThat(OrderDetailItemResponse.of(item, order(OrderStatus.PAID), false, now).isCancellable()).isFalse();
	}

	private Order order(OrderStatus status) {
		Order order = BeanUtils.instantiateClass(Order.class);
		ReflectionTestUtils.setField(order, "status", status);
		return order;
	}
}
