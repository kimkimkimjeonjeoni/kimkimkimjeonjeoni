package com.kimkimkimjeonjeoni.domain.order.facade;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.BusinessException;
import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.claim.service.ClaimService;
import com.kimkimkimjeonjeoni.domain.customer.service.PurchaseService;
import com.kimkimkimjeonjeoni.domain.order.dto.response.OrderItemConfirmResponse;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.entity.ProductSnapshot;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderItemRepository;
import com.kimkimkimjeonjeoni.domain.order.repository.OrderRepository;
import com.kimkimkimjeonjeoni.domain.order.service.OrderService;

/**
 * 주문 상품 구매 확정 테스트
 */
@ExtendWith(MockitoExtension.class)
class OrderItemConfirmTest {

	private static final Long CUSTOMER_ID = 1L;
	private static final Long ORDER_ID = 100L;
	private static final Long ITEM_ID = 10L;
	private static final long PRICE = 10_000L;

	@Mock
	private ClaimService claimService;
	@Mock
	private PurchaseService purchaseService;
	@Mock
	private OrderRepository orderRepository;
	@Mock
	private OrderItemRepository orderItemRepository;

	private Order order;
	private OrderItem item;
	private OrderFacade orderFacade;

	@BeforeEach
	void setUp() {
		// 구매 확정에서 쓰지 않는 의존성은 null 로 둔다
		orderFacade = new OrderFacade(claimService, new OrderService(orderRepository, orderItemRepository),
			null, null, null, null, null, purchaseService, null, null, null);
			null, null, null, null, null, null, null, null, null);

		order = BeanUtils.instantiateClass(Order.class);
		ReflectionTestUtils.setField(order, "id", ORDER_ID);
		ReflectionTestUtils.setField(order, "status", OrderStatus.PAID);
		item = orderItem(ITEM_ID, OrderItemStatus.DELIVERED);

		given(orderRepository.findByIdAndCustomerIdForUpdate(ORDER_ID, CUSTOMER_ID)).willReturn(Optional.of(order));
		given(orderItemRepository.findByIdAndOrderId(ITEM_ID, ORDER_ID)).willReturn(Optional.of(item));
	}

	@Test
	@DisplayName("배송 완료된 상품을 확정하고, 남은 상품이 있으면 주문은 완료되지 않는다")
	void confirmOrderItem_delivered_isConfirmed() {
		given(orderItemRepository.findAllByOrderIdOrderByIdAsc(ORDER_ID))
			.willReturn(List.of(item, orderItem(11L, OrderItemStatus.DELIVERING)));

		OrderItemConfirmResponse response = orderFacade.confirmOrderItem(CUSTOMER_ID, ORDER_ID, ITEM_ID);

		assertThat(response.getStatus()).isEqualTo(OrderItemStatus.CONFIRMED);
		assertThat(response.getConfirmedAt()).isNotNull();
		assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
		verify(purchaseService).addPurchase(CUSTOMER_ID, ORDER_ID, ITEM_ID, PRICE);
	}

	@Test
	@DisplayName("진행 중인 클레임이 있으면 확정할 수 없다")
	void confirmOrderItem_activeClaim_throwsException() {
		given(claimService.hasActiveClaim(ITEM_ID)).willReturn(true);

		assertThatThrownBy(() -> orderFacade.confirmOrderItem(CUSTOMER_ID, ORDER_ID, ITEM_ID))
			.isInstanceOf(BusinessException.class)
			.extracting("errorCode")
			.isEqualTo(OrderErrorCode.ORDER_ITEM_HAS_ACTIVE_CLAIM);

		assertThat(item.getStatus()).isEqualTo(OrderItemStatus.DELIVERED);
		verifyNoInteractions(purchaseService);
	}

	@Test
	@DisplayName("마지막 남은 상품을 확정하면 주문이 완료된다")
	void confirmOrderItem_lastItem_completesOrder() {
		given(orderItemRepository.findAllByOrderIdOrderByIdAsc(ORDER_ID))
			.willReturn(List.of(item, orderItem(11L, OrderItemStatus.CANCELLED)));

		orderFacade.confirmOrderItem(CUSTOMER_ID, ORDER_ID, ITEM_ID);

		assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
	}

	private OrderItem orderItem(Long id, OrderItemStatus status) {
		OrderItem orderItem = BeanUtils.instantiateClass(OrderItem.class);
		ReflectionTestUtils.setField(orderItem, "id", id);
		ReflectionTestUtils.setField(orderItem, "status", status);
		ProductSnapshot product = BeanUtils.instantiateClass(ProductSnapshot.class);
		ReflectionTestUtils.setField(product, "unitPrice", PRICE);
		ReflectionTestUtils.setField(orderItem, "product", product);
		ReflectionTestUtils.setField(orderItem, "quantity", 1);
		return orderItem;
	}
}
