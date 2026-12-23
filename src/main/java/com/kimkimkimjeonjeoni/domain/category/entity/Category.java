package com.kimkimkimjeonjeoni.domain.category.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "categories", indexes = @Index(name = "idx_category_parent_id", columnList = "parent_id"),
	uniqueConstraints = @UniqueConstraint(name = "uk_category_parent_key_name", columnNames = {
		"parent_key", "name"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category {

	// 대분류(1) > 중분류(2) > 소분류(3)
	public static final int MAX_DEPTH = 3;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 50)
	private String name;

	// 대분류는 null, 같은 도메인이지만 트리 조회 편의를 위해 ID 참조
	private Long parentId;

	// 유니크 제약용 컬럼. 유니크 제약은 null 을 서로 다른 값으로 보아 대분류의 중복을 막지 못하므로,
	// DB 가 parent_id 를 null 대신 0 으로 바꿔 자동으로 채운다 (애플리케이션에서는 쓰지 않는다)
	@Column(insertable = false, updatable = false,
		columnDefinition = "bigint generated always as (coalesce(parent_id, 0)) stored")
	private Long parentKey;

	@Column(nullable = false)
	private int depth;

	// 같은 부모 아래에서의 노출 순서
	@Column(nullable = false)
	private int sortOrder;

	@Builder(access = AccessLevel.PRIVATE)
	private Category(String name, Long parentId, int depth, int sortOrder) {
		this.name = name;
		this.parentId = parentId;
		this.depth = depth;
		this.sortOrder = sortOrder;
	}

	// parent 가 null 이면 대분류, 깊이 검증(MAX_DEPTH 초과 여부)은 서비스에서 canHaveChild()로 한다
	public static Category create(String name, Category parent, int sortOrder) {
		return Category.builder()
			.name(name)
			.parentId(parent == null ? null : parent.getId())
			.depth(parent == null ? 1 : parent.getDepth() + 1)
			.sortOrder(sortOrder)
			.build();
	}

	public void update(String name, int sortOrder) {
		this.name = name;
		this.sortOrder = sortOrder;
	}

	// 상품은 소분류에만 등록할 수 있다
	public boolean isLeaf() {
		return depth == MAX_DEPTH;
	}

	public boolean canHaveChild() {
		return depth < MAX_DEPTH;
	}
}
