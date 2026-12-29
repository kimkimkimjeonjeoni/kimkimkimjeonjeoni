package com.kimkimkimjeonjeoni.domain.order.repository.dto;

import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class OrderItemStatusCount {
	private final OrderItemStatus status;
	private final long count;
}
