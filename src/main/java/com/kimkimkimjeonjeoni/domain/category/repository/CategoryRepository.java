package com.kimkimkimjeonjeoni.domain.category.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	// 트리 조회용: 같은 부모 안에서 정렬 순서대로
	List<Category> findAllByOrderBySortOrderAscIdAsc();

	// 하위 카테고리가 있으면 삭제할 수 없다
	boolean existsByParentId(Long parentId);

	// parentId 가 null 이면 IS NULL 조건으로 조회된다 (대분류끼리 이름 중복 확인)
	boolean existsByParentIdAndName(Long parentId, String name);

	boolean existsByParentIdAndNameAndIdNot(Long parentId, String name, Long id);
}
