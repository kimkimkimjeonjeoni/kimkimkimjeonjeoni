package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Collection;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;

// 조건이 있을 때만 붙는 동적 쿼리라서 메서드 이름 대신 QueryDSL 로 구현한다
public interface ProductSearchRepository {

	// keyword 외의 조건은 null 이면 적용하지 않는다
	Page<Product> searchApprovedProducts(String keyword, Collection<Long> categoryIds, Long brandId,
		Integer minPrice, Integer maxPrice, Pageable pageable);
}
