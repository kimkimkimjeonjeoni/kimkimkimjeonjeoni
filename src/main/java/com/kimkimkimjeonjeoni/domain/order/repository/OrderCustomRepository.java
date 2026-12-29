package com.kimkimkimjeonjeoni.domain.order.repository;

import org.springframework.data.domain.Page;

import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;

public interface OrderCustomRepository {

	Page<Order> findOrderList(Long userId, OrderSearchRequest request);
}
