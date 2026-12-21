package com.kimkimkimjeonjeoni.domain.category.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

	// 하위 카테고리가 있으면 삭제할 수 없다
	boolean existsByParentId(Long parentId);
}
