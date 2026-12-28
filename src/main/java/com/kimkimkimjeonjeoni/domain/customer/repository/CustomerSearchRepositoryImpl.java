package com.kimkimkimjeonjeoni.domain.customer.repository;

import static com.kimkimkimjeonjeoni.domain.customer.entity.QCustomer.*;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import com.kimkimkimjeonjeoni.domain.customer.entity.Customer;
import com.kimkimkimjeonjeoni.domain.customer.enums.GradeName;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CustomerSearchRepositoryImpl implements CustomerSearchRepository {

	private final JPAQueryFactory queryFactory;

	@Override
	public Page<Customer> findCustomerList(String keyword, GradeName grade, Sort.Direction direction,
		Pageable pageable) {

		// 1. 현재 페이지에 보여줄 회원 조회
		List<Customer> customerList = queryFactory
			.selectFrom(customer)
			.where(containsKeyword(keyword), eqGrade(grade)) // null인 조건은 무시됨
			.orderBy(direction.isAscending() ? customer.id.asc() : customer.id.desc()) // 오래된순 : 최신순
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();

		// 2. 조건에 맞는 전체 회원 수 조회
		Long totalCount = queryFactory
			.select(customer.count())
			.from(customer)
			.where(containsKeyword(keyword), eqGrade(grade))
			.fetchOne();

		// 3. Page로 묶어서 반환
		return new PageImpl<>(customerList, pageable, totalCount);
	}

	// loginId 또는 nickname에 검색어 포함 (검색어가 없으면 조건 x)
	private BooleanExpression containsKeyword(String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return null;
		}

		String trimmedKeyword = keyword.trim(); // 앞 뒤 공백제거
		return customer.loginId.contains(trimmedKeyword)
			.or(customer.nickname.contains(trimmedKeyword));
	}

	// 등급 일치 (등급을 선택하지 않으면 조건 x)
	private BooleanExpression eqGrade(GradeName grade) {
		if (grade == null) {
			return null;
		}
		return customer.grade.eq(grade);
	}
}
