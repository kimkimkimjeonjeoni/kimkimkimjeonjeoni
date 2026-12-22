package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;

// 셀러 도메인 파일을 수정하지 않고 상품 등록에 필요한 브랜드 ID 만 읽는다 (읽기 전용)
public interface SellerBrandRepository extends Repository<Seller, Long> {

	@Query("select s.brandId from Seller s where s.id = :sellerId")
	Optional<Long> findBrandIdBySellerId(
		@Param("sellerId")
		Long sellerId);
}
