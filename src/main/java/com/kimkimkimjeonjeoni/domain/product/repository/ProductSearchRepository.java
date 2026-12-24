package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;

// 고객에게 보여줄 상품을 조회한다. 승인되었고 삭제되지 않았으며 셀러가 정지되지 않은 상품만 찾는다
// 조건이 있을 때만 붙는 동적 쿼리라서 메서드 이름 대신 QueryDSL 로 구현한다
public interface ProductSearchRepository {

	Optional<Product> findApprovedProduct(Long productId);

	// categoryIds 가 null 이면 전체 카테고리를 조회한다
	Page<Product> findApprovedProductList(Collection<Long> categoryIds, Pageable pageable);

	// keyword 외의 조건은 null 이면 적용하지 않는다
	Page<Product> findApprovedProductList(String keyword, Collection<Long> categoryIds, Long brandId,
		Long minPrice, Long maxPrice, Pageable pageable);
}
