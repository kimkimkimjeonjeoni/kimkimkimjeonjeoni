package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Collection;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

public interface ProductRepository extends JpaRepository<Product, Long> {

	// 카테고리에 상품이 있으면 카테고리를 삭제할 수 없다
	boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);

	Optional<Product> findByIdAndDeletedAtIsNull(Long productId);

	Page<Product> findAllBySellerIdAndDeletedAtIsNull(Long sellerId, Pageable pageable);

	Page<Product> findAllBySellerIdAndStatusAndDeletedAtIsNull(Long sellerId, ProductStatus status,
		Pageable pageable);

	Page<Product> findAllByDeletedAtIsNull(Pageable pageable);

	Page<Product> findAllByStatusAndDeletedAtIsNull(ProductStatus status, Pageable pageable);

	Page<Product> findAllByCategoryIdInAndStatusAndDeletedAtIsNull(Collection<Long> categoryIds,
		ProductStatus status, Pageable pageable);

	Optional<Product> findByIdAndStatusAndDeletedAtIsNull(Long productId, ProductStatus status);
}
