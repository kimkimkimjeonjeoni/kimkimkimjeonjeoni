package com.kimkimkimjeonjeoni.domain.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

	// 카테고리에 상품이 있으면 카테고리를 삭제할 수 없다
	boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);
}
