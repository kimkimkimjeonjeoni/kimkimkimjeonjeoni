package com.kimkimkimjeonjeoni.domain.order.component.scheduler;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.customer.service.PurchaseService;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

@ExtendWith(MockitoExtension.class)
class OrderAutoConfirmProcessorTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long ORDER_ID = 100L;
	private static final long PRICE = 10_000L;
	private static final LocalDateTime DEADLINE = LocalDateTime.now().minusDays(7);

	@Mock
	private OrderService orderService;
	@Mock
	private ClaimService claimService;
	@Mock
	private PurchaseService purchaseService;

	@InjectMocks
	private OrderAutoConfirmProcessor processor;

	private Order order;

	@BeforeEach
	void setUp() {
		order = BeanUtils.instantiateClass(Order.class);
		ReflectionTestUtils.setField(order, "customerId", CUSTOMER_ID);
		ReflectionTestUtils.setField(order, "status", OrderStatus.PAID);
		given(orderService.findOrderForUpdate(ORDER_ID)).willReturn(order);
	}

	@Test
	@DisplayName("배송 완료 후 7일이 지난 상품만 자동으로 확정한다")
	void confirm_onlyItemsPastDeadline() {
		OrderItem expired = deliveredItem(1L, DEADLINE.minusMinutes(1));
		OrderItem recent = deliveredItem(2L, DEADLINE.plusMinutes(1));
		given(orderService.findOrderItemList(ORDER_ID)).willReturn(List.of(expired, recent));
		given(claimService.findActiveClaimOrderItemIds(anyCollection())).willReturn(Set.of());

		processor.confirm(ORDER_ID, DEADLINE);

		assertThat(expired.getStatus()).isEqualTo(OrderItemStatus.CONFIRMED);
		assertThat(recent.getStatus()).isEqualTo(OrderItemStatus.DELIVERED);
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
		verify(purchaseService).addPurchase(CUSTOMER_ID, ORDER_ID, 1L, PRICE);
		verifyNoMoreInteractions(purchaseService);
	}

	@Test
	@DisplayName("진행 중인 클레임이 있는 상품은 확정하지 않는다")
	void confirm_activeClaim_isSkipped() {
		OrderItem claimed = deliveredItem(1L, DEADLINE.minusDays(1));
		given(orderService.findOrderItemList(ORDER_ID)).willReturn(List.of(claimed));
		given(claimService.findActiveClaimOrderItemIds(anyCollection())).willReturn(Set.of(1L));

		processor.confirm(ORDER_ID, DEADLINE);

		assertThat(claimed.getStatus()).isEqualTo(OrderItemStatus.DELIVERED);
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
		verifyNoInteractions(purchaseService);
	}

	private OrderItem deliveredItem(Long id, LocalDateTime deliveredAt) {
		OrderItem item = BeanUtils.instantiateClass(OrderItem.class);
		ReflectionTestUtils.setField(item, "id", id);
		ReflectionTestUtils.setField(item, "status", OrderItemStatus.DELIVERED);
		ReflectionTestUtils.setField(item, "deliveredAt", deliveredAt);
		ProductSnapshot product = BeanUtils.instantiateClass(ProductSnapshot.class);
		ReflectionTestUtils.setField(product, "unitPrice", PRICE);
		ReflectionTestUtils.setField(item, "product", product);
		ReflectionTestUtils.setField(item, "quantity", 1);
		return item;
	}
}
