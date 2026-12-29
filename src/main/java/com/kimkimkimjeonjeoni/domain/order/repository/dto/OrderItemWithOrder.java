package com.kimkimkimjeonjeoni.domain.order.repository.dto;

import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class OrderItemWithOrder {
	private final OrderItem orderItem;
	private final Order order;
}
