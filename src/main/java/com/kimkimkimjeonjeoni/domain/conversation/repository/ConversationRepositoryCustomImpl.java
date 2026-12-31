package com.kimkimkimjeonjeoni.domain.conversation.repository;

import static com.kimkimkimjeonjeoni.domain.conversation.entity.QConversation.*;
import static com.kimkimkimjeonjeoni.domain.customer.entity.QCustomer.*;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.support.PageableExecutionUtils;

import com.kimkimkimjeonjeoni.domain.conversation.dto.conversation.request.AdminConversationSearchCond;
import com.kimkimkimjeonjeoni.domain.conversation.entity.Conversation;
import com.kimkimkimjeonjeoni.domain.conversation.enums.ConversationStatus;
import com.kimkimkimjeonjeoni.domain.conversation.enums.InquiryType;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.JPAExpressions;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ConversationRepositoryCustomImpl implements ConversationRepositoryCustom {

	private final JPAQueryFactory queryFactory;

	@Override
	public Page<Conversation> findAdminConversationList(Long adminId, AdminConversationSearchCond cond) {
		Pageable pageable = cond.toPageable();

		List<Conversation> content = queryFactory
			.selectFrom(conversation)
			.where(searchConditions(adminId, cond))
			.orderBy(orderBy(cond.getStatus()))
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();

		JPAQuery<Long> countQuery = queryFactory
			.select(conversation.count())
			.from(conversation)
			.where(searchConditions(adminId, cond));

		// 필요한 경우만 카운트 쿼리 실행
		return PageableExecutionUtils.getPage(content, pageable, countQuery::fetchOne);
	}

	private BooleanExpression[] searchConditions(Long adminId, AdminConversationSearchCond cond) {
		return new BooleanExpression[] {
			status(adminId, cond.getStatus()),
			inquiryType(cond.getInquiryType()),
			createdFrom(cond.getFrom()),
			createdTo(cond.getTo()),
			customerKeyword(cond.getCustomerKeyword())
		};
	}

	// 정렬은 규칙 강제
	private OrderSpecifier<Long> orderBy(ConversationStatus status) {
		return switch (status) {
			case WAITING -> conversation.id.asc(); // 먼저 생성된 문의 순
			case IN_PROGRESS, CLOSED -> conversation.lastMessageId.desc(); // 최근 메시지 순
		};
	}

	private BooleanExpression status(Long adminId, ConversationStatus status) {
		return switch (status) {
			case WAITING -> conversation.status.eq(status); // 전체 대기 중
			// 본인 담당 상담 중, 완료
			case IN_PROGRESS, CLOSED -> conversation.adminId.eq(adminId).and(conversation.status.eq(status));
		};
	}

	private BooleanExpression inquiryType(InquiryType inquiryType) {
		return (inquiryType == null) ? null : conversation.inquiryType.eq(inquiryType);
	}

	private BooleanExpression createdFrom(LocalDateTime from) {
		return (from == null) ? null : conversation.createdAt.goe(from);
	}

	private BooleanExpression createdTo(LocalDateTime to) {
		return (to == null) ? null : conversation.createdAt.lt(to);
	}

	private BooleanExpression customerKeyword(String keyword) {
		if (keyword == null) {
			return null;
		}

		return conversation.customerId.in(
			JPAExpressions.select(customer.id)
				.from(customer)
				.where(customer.nickname.contains(keyword).or(customer.email.contains(keyword))));
	}
}
