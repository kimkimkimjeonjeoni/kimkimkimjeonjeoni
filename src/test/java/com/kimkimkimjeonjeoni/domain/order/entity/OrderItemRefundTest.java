package com.kimkimkimjeonjeoni.domain.order.entity;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.BeanUtils;
import org.springframework.test.util.ReflectionTestUtils;

import com.kimkimkimjeonjeoni.common.exception.errorcode.OrderErrorCode;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

/**
 * 주문 상품 부분 환불 테스트
 */
class OrderItemRefundTest {

	@Test
	@DisplayName("나눠서 환불할 수 있고, 남은 수량이나 금액을 넘으면 환불되지 않는다")
	void refund_accumulatesWithinLimit() {
		OrderItem item = orderItem(OrderItemStatus.DELIVERED); // 3개, 결제 금액 10,000원

		item.refund(1, 3_333);

		assertThatThrownBy(() -> item.refund(3, 1_000))
			.extracting("errorCode").isEqualTo(OrderErrorCode.REFUND_EXCEEDS_ORDER_ITEM);
		assertThatThrownBy(() -> item.refund(1, 6_668))
			.extracting("errorCode").isEqualTo(OrderErrorCode.REFUND_EXCEEDS_ORDER_ITEM);
		assertThat(item.getRemainingQuantity()).isEqualTo(2);
		assertThat(item.getRefundableAmount()).isEqualTo(6_667);

		item.refund(2, 6_667);

		assertThat(item.isFullyRefunded()).isTrue();
		assertThat(item.getRefundableAmount()).isZero();
	}

	@ParameterizedTest
	@EnumSource(value = OrderItemStatus.class, names = {"ORDERED", "DELIVERED"}, mode = EnumSource.Mode.EXCLUDE)
	@DisplayName("취소나 반품할 수 없는 상태이면 환불할 수 없다")
	void refund_notRefundableStatus_throws(OrderItemStatus status) {
		OrderItem item = orderItem(status);

		assertThatThrownBy(() -> item.refund(1, 1_000))
			.extracting("errorCode").isEqualTo(OrderErrorCode.INVALID_ORDER_ITEM_STATUS);
		assertThat(item.getRefundedQuantity()).isZero();
	}

	private OrderItem orderItem(OrderItemStatus status) {
		ProductSnapshot product = BeanUtils.instantiateClass(ProductSnapshot.class);
		ReflectionTestUtils.setField(product, "unitPrice", 4_000L);
		OrderItem item = BeanUtils.instantiateClass(OrderItem.class);
		ReflectionTestUtils.setField(item, "product", product);
		ReflectionTestUtils.setField(item, "quantity", 3);
		ReflectionTestUtils.setField(item, "sellerDiscountAmount", 2_000L);
		ReflectionTestUtils.setField(item, "status", status);
		return item;
	}
}
