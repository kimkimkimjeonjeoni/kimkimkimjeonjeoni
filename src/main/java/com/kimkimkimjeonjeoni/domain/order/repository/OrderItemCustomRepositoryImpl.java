package com.kimkimkimjeonjeoni.domain.order.repository;

import static com.kimkimkimjeonjeoni.domain.order.entity.QOrder.*;
import static com.kimkimkimjeonjeoni.domain.order.entity.QOrderItem.*;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;

import com.kimkimkimjeonjeoni.domain.order.dto.request.SellerOrderItemSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderItemStatus;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemWithOrder;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Projections;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderItemCustomRepositoryImpl implements OrderItemCustomRepository {

	private final JPAQueryFactory jpaQueryFactory;

	@Override
	public Page<OrderItemWithOrder> findOrderItemList(Long brandId, SellerOrderItemSearchRequest request) {

		Pageable pageable = request.toPageable();
		BooleanExpression[] conditions = orderItemSearchConditions(brandId, request);

		List<OrderItemWithOrder> result = jpaQueryFactory
			.select(Projections.constructor(OrderItemWithOrder.class, orderItem, order))
			.from(orderItem)
			.join(order).on(order.id.eq(orderItem.orderId))
			.where(conditions)
			.orderBy(orderBy(request))
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();

		JPAQuery<Long> countQuery = jpaQueryFactory
			.select(orderItem.count())
			.from(orderItem)
			.join(order).on(order.id.eq(orderItem.orderId))
			.where(conditions);

		return PageableExecutionUtils.getPage(result, pageable, countQuery::fetchOne);
	}

	// ===================================== CONDITIONS ============================================

	private BooleanExpression[] orderItemSearchConditions(Long brandId, SellerOrderItemSearchRequest request) {
		return new BooleanExpression[] {
			orderItem.product.brandId.eq(brandId),
			paidOrRefundedCondition(),
			statusCondition(request.getStatus()),
			keywordCondition(request.getKeyword()),
			startDateCondition(request.getStartDate()),
			endDateCondition(request.getEndDate())
		};
	}

	private BooleanExpression paidOrRefundedCondition() {
		return order.status.in(OrderStatus.PAID_STATUSES).or(orderItem.refundedQuantity.gt(0));
	}

	private BooleanExpression statusCondition(OrderItemStatus status) {
		return status == null ? null : orderItem.status.eq(status);
	}

	// 주문번호 또는 상품명
	private BooleanExpression keywordCondition(String keyword) {
		return keyword == null ? null
			: order.orderNumber.contains(keyword).or(orderItem.product.productName.contains(keyword));
	}

	private BooleanExpression startDateCondition(LocalDate startDate) {
		return startDate == null ? null : order.createdAt.goe(startDate.atStartOfDay());
	}

	private BooleanExpression endDateCondition(LocalDate endDate) {
		return endDate == null ? null : order.createdAt.lt(endDate.plusDays(1).atStartOfDay());
	}

	// ===================================== SORT ============================================

	// 주문일 기준, 같은 시각이면 주문 상품 ID로 순서 고정
	private OrderSpecifier<?>[] orderBy(SellerOrderItemSearchRequest request) {
		if (request.isAscending()) {
			return new OrderSpecifier<?>[] {order.createdAt.asc(), orderItem.id.asc()};
		}
		return new OrderSpecifier<?>[] {order.createdAt.desc(), orderItem.id.desc()};
	}

}
