package com.kimkimkimjeonjeoni.domain.review.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.review.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {
	// 주문 품목당 1리뷰 중복 체크용
	boolean existsByOrderItemId(Long orderItemId);

	// 삭제되지 않은 리뷰 단건 조회 (수정/삭제/상세용)
	Optional<Review> findByIdAndDeletedAtIsNull(Long reviewId);

	// 상품별 리뷰 목록 조회 (소프트 딜리트 제외, 페이징)
	Page<Review> findAllByProductIdAndDeletedAtIsNull(Long productId, Pageable pageable);

	// 내가 작성한 리뷰 목록 조회 (소프트 딜리트 제외, 페이징)
	Page<Review> findAllByMemberIdAndDeletedAtIsNull(Long memberId, Pageable pageable);
}
