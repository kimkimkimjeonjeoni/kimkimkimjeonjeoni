package com.kimkimkimjeonjeoni.domain.order.repository;

import static com.kimkimkimjeonjeoni.domain.order.entity.QOrder.*;
import static com.kimkimkimjeonjeoni.domain.order.entity.QOrderItem.*;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;

import com.kimkimkimjeonjeoni.domain.order.dto.request.OrderSearchRequest;
import com.kimkimkimjeonjeoni.domain.order.entity.Order;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCustomRepositoryImpl implements OrderCustomRepository {

	private final JPAQueryFactory jpaQueryFactory;

	@Override
	public Page<Order> findOrderList(Long customerId, OrderSearchRequest request) {

		Pageable pageable = request.toPageable();
		BooleanExpression[] conditions = orderSearchConditions(customerId, request);

		List<Order> result = jpaQueryFactory
			.selectFrom(order)
			.where(conditions)
			.orderBy(order.createdAt.desc(), order.id.desc())
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();

		JPAQuery<Long> countQuery = jpaQueryFactory
			.select(order.count())
			.from(order)
			.where(conditions);

		return PageableExecutionUtils.getPage(result, pageable, countQuery::fetchOne);
	}

	// ===================================== CONDITIONS ============================================

	private BooleanExpression[] orderSearchConditions(Long customerId, OrderSearchRequest request) {
		return new BooleanExpression[] {
			order.customerId.eq(customerId),
			keywordCondition(request.getKeyword()),
			statusCondition(request.getStatus()),
			startDateCondition(request.getStartDate()),
			endDateCondition(request.getEndDate())
		};
	}

	private BooleanExpression keywordCondition(String keyword) {
		return keyword == null ? null : JPAExpressions.selectOne()
			.from(orderItem)
			.where(orderItem.orderId.eq(order.id),
				orderItem.product.productName.contains(keyword))
			.exists();
	}

	private BooleanExpression statusCondition(OrderStatus status) {
		return status == null ? null : order.status.eq(status);
	}

	private BooleanExpression startDateCondition(LocalDate startDate) {
		return startDate == null ? null : order.createdAt.goe(startDate.atStartOfDay());
	}

	private BooleanExpression endDateCondition(LocalDate endDate) {
		return endDate == null ? null : order.createdAt.lt(endDate.plusDays(1).atStartOfDay());
	}

}
