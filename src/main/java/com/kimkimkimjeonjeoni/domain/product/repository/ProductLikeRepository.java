package com.kimkimkimjeonjeoni.domain.product.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.product.entity.ProductLike;

public interface ProductLikeRepository extends JpaRepository<ProductLike, Long> {

	boolean existsByCustomerIdAndProductId(Long customerId, Long productId);

	// 조회 후 삭제하면 같은 취소 요청 두 개가 모두 조회에 성공해서 좋아요 수가 두 번 줄어든다
	// 삭제를 한 문장으로 처리하고 지운 행 수로 성공 여부를 판단한다
	@Modifying
	@Query("delete from ProductLike pl where pl.customerId = :customerId and pl.productId = :productId")
	int deleteByCustomerIdAndProductId(
		@Param("customerId")
		Long customerId,
		@Param("productId")
		Long productId);
}
