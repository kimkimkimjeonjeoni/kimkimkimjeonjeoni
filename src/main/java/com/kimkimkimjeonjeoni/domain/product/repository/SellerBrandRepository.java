package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;

// 브랜드 도메인 파일을 수정하지 않고 상품 등록에 필요한 브랜드 ID 만 읽는다 (읽기 전용)
public interface SellerBrandRepository extends Repository<Brand, Long> {

	// 셀러와 브랜드는 1:1 이고 연결 정보는 Brand.sellerId 에만 있다. 삭제된 브랜드로는 상품을 등록할 수 없다
	@Query("select b.id from Brand b where b.sellerId = :sellerId and b.deletedAt is null")
	Optional<Long> findBrandIdBySellerId(
		@Param("sellerId")
		Long sellerId);
}
