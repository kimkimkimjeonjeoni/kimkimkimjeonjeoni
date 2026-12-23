package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long> {

	// 카테고리에 상품이 있으면 카테고리를 삭제할 수 없다
	boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);

	Optional<Product> findByIdAndDeletedAtIsNull(Long productId);

	// 재고를 바꾸는 곳(셀러 재고 수정, 주문 차감·복구)은 모두 이 조회로 행을 잠근 뒤 수정한다
	// 잠그지 않으면 셀러가 재고를 덮어쓰는 사이에 주문이 차감한 수량이 사라질 수 있다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select p from Product p where p.id = :productId and p.deletedAt is null")
	Optional<Product> findByIdForUpdate(
		@Param("productId")
		Long productId);

	Page<Product> findAllBySellerIdAndDeletedAtIsNull(Long sellerId, Pageable pageable);

	Page<Product> findAllBySellerIdAndStatusAndDeletedAtIsNull(Long sellerId, ProductStatus status,
		Pageable pageable);

	Page<Product> findAllByStatusAndDeletedAtIsNull(ProductStatus status, Pageable pageable);

	Page<Product> findAllByCategoryIdInAndStatusAndDeletedAtIsNull(Collection<Long> categoryIds,
		ProductStatus status, Pageable pageable);

	Optional<Product> findByIdAndStatusAndDeletedAtIsNull(Long productId, ProductStatus status);

	// 주문 가능한 상품을 브랜드 이름과 함께 조회
	@Query("""
			SELECT new com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo(
					p.id,
					p.brandId,
					b.name,
					p.name,
					p.price,
					p.thumbnailUrl
					)
			FROM Product p
			JOIN Brand b ON b.id = p.brandId
			WHERE p.id IN :productIds
				AND p.status = :status
				AND p.deletedAt is NULL
				AND b.deletedAt IS NULL
		""")
	List<ProductOrderInfo> findAllOrderInfoByIdWithBrand(
		@Param("productIds")
		Collection<Long> productIds,
		@Param("status")
		ProductStatus status);
}
