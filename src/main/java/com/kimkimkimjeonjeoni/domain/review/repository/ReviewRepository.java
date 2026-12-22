package com.kimkimkimjeonjeoni.domain.review.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.review.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {
}
