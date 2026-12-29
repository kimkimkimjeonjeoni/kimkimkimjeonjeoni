package com.kimkimkimjeonjeoni.domain.order.repository;

import org.springframework.data.domain.Page;

import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemWithOrder;

public interface OrderItemCustomRepository {
	Page<OrderItemWithOrder> findOrderItemList(Long brandId, SellerOrderItemSearchRequest request);
}
