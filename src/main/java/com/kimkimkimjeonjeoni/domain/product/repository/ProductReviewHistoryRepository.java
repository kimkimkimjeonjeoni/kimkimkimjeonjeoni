package com.kimkimkimjeonjeoni.domain.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.product.entity.ProductReviewHistory;

public interface ProductReviewHistoryRepository extends JpaRepository<ProductReviewHistory, Long> {
}
