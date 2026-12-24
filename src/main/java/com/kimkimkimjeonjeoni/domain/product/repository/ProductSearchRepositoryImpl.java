package com.kimkimkimjeonjeoni.domain.product.repository;

import static com.kimkimkimjeonjeoni.domain.product.entity.QProduct.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.support.PageableExecutionUtils;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.ComparableExpressionBase;
import com.querydsl.jpa.impl.JPAQueryFactory;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductSearchRepositoryImpl implements ProductSearchRepository {

	private final JPAQueryFactory queryFactory;

	@Override
	public Page<Product> findApprovedProductList(String keyword, Collection<Long> categoryIds, Long brandId,
		Long minPrice, Long maxPrice, Pageable pageable) {
		// where 에 넘긴 null 은 무시되므로 값이 없는 조건은 쿼리에서 빠진다
		BooleanExpression[] conditions = {
			product.status.eq(ProductStatus.APPROVED),
			product.deletedAt.isNull(),
			// contains 는 % 와 _ 를 이스케이프해서, 사용자가 입력해도 와일드카드가 아닌 글자로 찾는다
			product.name.contains(keyword),
			categoryIds == null ? null : product.categoryId.in(categoryIds),
			brandId == null ? null : product.brandId.eq(brandId),
			minPrice == null ? null : product.price.goe(minPrice),
			maxPrice == null ? null : product.price.loe(maxPrice)
		};

		List<Product> content = queryFactory.selectFrom(product)
			.where(conditions)
			.orderBy(createOrderSpecifiers(pageable.getSort()))
			.offset(pageable.getOffset())
			.limit(pageable.getPageSize())
			.fetch();

		// 첫 페이지가 다 차지 않는 등 전체 개수를 알 수 있으면 count 쿼리를 생략한다
		return PageableExecutionUtils.getPage(content, pageable, () -> queryFactory.select(product.count())
			.from(product)
			.where(conditions)
			.fetchOne());
	}

	private OrderSpecifier<?>[] createOrderSpecifiers(Sort sort) {
		List<OrderSpecifier<?>> specifiers = new ArrayList<>();
		for (Sort.Order order : sort) {
			ComparableExpressionBase<?> path = findSortPath(order.getProperty());
			specifiers.add(order.isAscending() ? path.asc() : path.desc());
		}
		// 가격이나 좋아요 수가 같은 상품이 페이지마다 중복되거나 빠지지 않도록 마지막에 id 로 순서를 고정한다
		if (sort.getOrderFor("id") == null) {
			specifiers.add(product.id.desc());
		}
		return specifiers.toArray(OrderSpecifier[]::new);
	}

	private ComparableExpressionBase<?> findSortPath(String property) {
		return switch (property) {
			case "id" -> product.id;
			case "price" -> product.price;
			case "likeCount" -> product.likeCount;
			default -> throw new IllegalArgumentException("지원하지 않는 정렬 기준입니다: " + property);
		};
	}
}
