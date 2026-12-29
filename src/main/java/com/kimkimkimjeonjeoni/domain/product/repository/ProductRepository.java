package com.kimkimkimjeonjeoni.domain.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo;
import com.kimkimkimjeonjeoni.domain.product.entity.Product;
import com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus;

import jakarta.persistence.LockModeType;

public interface ProductRepository extends JpaRepository<Product, Long>, ProductSearchRepository {

	// 카테고리에 상품이 있으면 카테고리를 삭제할 수 없다
	boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);

	// 재고 차감이 실패한 이유를 찾을 때 쓴다
	// 일반 조회는 트랜잭션이 처음 조회한 시점의 상태를 보므로, FOR SHARE 로 최신 상태를 읽는다
	@Query(value = """
		select p.id from products p
		where p.id = :productId and p.status = 'APPROVED' and p.deleted_at is null
			and not exists (
				select s.id from sellers s
				where s.id = p.seller_id and s.status = 'SUSPENDED'
				for share
			)
			and not exists (
				select b.id from brands b
				where b.id = p.brand_id and b.deleted_at is not null
				for share
			)
		for share""", nativeQuery = true)
	Optional<Long> findApprovedIdForShare(
		@Param("productId")
		Long productId);

	Optional<Product> findByIdAndDeletedAtIsNull(Long productId);

	// 상품을 수정하는 곳(셀러 수정, 관리자 심사)은 모두 이 조회로 행을 잠근 뒤 수정한다
	// 주문의 재고 차감·복구는 decreaseStock, restoreStock 을 쓴다. UPDATE 도 같은 행을 잠그므로 서로 순서대로 처리된다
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

	Optional<Product> findByIdAndStatusAndDeletedAtIsNull(Long productId, ProductStatus status);

	// 좋아요 수는 읽고 더해서 쓰면 동시 요청끼리 덮어써서 숫자가 빠진다
	// 늘리거나 줄이기만 하면 되므로 DB가 한 문장으로 처리하는 원자적 UPDATE 를 쓴다
	// 그 사이 삭제되거나 승인이 풀렸거나 셀러가 정지된 상품은 늘리지 않고 0을 반환한다
	@Modifying(clearAutomatically = true)
	@Query("""
		update Product p set p.likeCount = p.likeCount + 1
		where p.id = :productId
			and p.status = com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus.APPROVED
			and p.deletedAt is null
			and not exists (
				select s.id from Seller s
				where s.id = p.sellerId
					and s.status = com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus.SUSPENDED
			)
		""")
	int increaseLikeCount(
		@Param("productId")
		Long productId);

	// 0 아래로 내려가지 않게 조건을 건다
	@Modifying(clearAutomatically = true)
	@Query("update Product p set p.likeCount = p.likeCount - 1 where p.id = :productId and p.likeCount > 0")
	int decreaseLikeCount(
		@Param("productId")
		Long productId);

	@Query("select p.likeCount from Product p where p.id = :productId")
	int findLikeCountById(
		@Param("productId")
		Long productId);

	// 삭제된 상품도 주문을 취소하면 재고를 복구하므로, 삭제 여부와 상관없이 조회한다
	@Query("select p.stock from Product p where p.id = :productId")
	int findStockById(
		@Param("productId")
		Long productId);

	// 조회한 뒤 계산하지 않고 DB의 최신 재고에서 바로 뺀다.
	//  재고가 부족하거나, 판매 중이 아니거나, 셀러가 정지되었거나, 브랜드가 삭제되었으면 0을 반환한다
	@Modifying
	@Query("""
		update Product p set p.stock = p.stock - :quantity
		where p.id = :productId and p.stock >= :quantity
			and p.status = com.kimkimkimjeonjeoni.domain.product.enums.ProductStatus.APPROVED
			and p.deletedAt is null
			and not exists (
				select s.id from Seller s
				where s.id = p.sellerId
					and s.status = com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus.SUSPENDED
			)
			and not exists (
				select b.id from Brand b
				where b.id = p.brandId and b.deletedAt is not null
			)""")
	int decreaseStock(
		@Param("productId")
		Long productId,
		@Param("quantity")
		int quantity);

	// 주문한 뒤에 상품이 삭제되거나 다시 심사 중이어도 취소가 막히지 않도록 상태를 확인하지 않는다
	@Modifying
	@Query("update Product p set p.stock = p.stock + :quantity where p.id = :productId")
	int restoreStock(
		@Param("productId")
		Long productId,
		@Param("quantity")
		int quantity);

	// 주문 가능한 상품을 브랜드 이름과 함께 조회
	@Query("""
			SELECT new com.kimkimkimjeonjeoni.domain.product.dto.info.ProductOrderInfo(
					p.id,
					p.brandId,
					b.name,
					p.name,
					p.price,
					p.stock,
					p.thumbnailUrl
					)
			FROM Product p
			JOIN Brand b ON b.id = p.brandId
			WHERE p.id IN :productIds
				AND p.status = :status
				AND p.deletedAt is NULL
				AND b.deletedAt IS NULL
				AND NOT EXISTS (
					SELECT s.id FROM Seller s
					WHERE s.id = p.sellerId
						AND s.status = com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus.SUSPENDED
				)
		""")
	List<ProductOrderInfo> findAllOrderInfoByIdWithBrand(
		@Param("productIds")
		Collection<Long> productIds,
		@Param("status")
		ProductStatus status);
}
