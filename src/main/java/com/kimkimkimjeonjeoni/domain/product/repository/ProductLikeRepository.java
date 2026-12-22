package com.kimkimkimjeonjeoni.domain.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.product.entity.ProductLike;

public interface ProductLikeRepository extends JpaRepository<ProductLike, Long> {

	boolean existsByCustomerIdAndProductId(Long customerId, Long productId);
}
