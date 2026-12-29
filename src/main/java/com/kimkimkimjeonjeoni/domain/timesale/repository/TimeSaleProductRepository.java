package com.kimkimkimjeonjeoni.domain.timesale.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo;
import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;

import jakarta.persistence.LockModeType;

public interface TimeSaleProductRepository extends JpaRepository<TimeSaleProduct, Long> {

	// 여러 타임세일의 상품을 한 번에 조회 (WHERE time_sale_id IN (...))
	List<TimeSaleProduct> findAllByTimeSaleIdIn(Collection<Long> timeSaleIds);

	// 한정 수량 차감·복구용: SELECT ... FOR UPDATE 로 타임세일 상품 행을 잠근다 (트랜잭션이 끝날 때 해제)
	// 진행 중인지 확인할 때 타임세일도 필요해서 같이 조회한다
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select tsp from TimeSaleProduct tsp join fetch tsp.timeSale where tsp.id = :id")
	Optional<TimeSaleProduct> findByIdForUpdate(
		@Param("id")
		Long id);

	// 상품 ID 목록 중 지금 진행 중인 타임세일 상품
	@Query("""
			SELECT new com.kimkimkimjeonjeoni.domain.timesale.dto.info.TimeSaleOrderInfo(
				tsp.id, tsp.productId, cast(tsp.salePrice as long), tsp.limitQuantity - tsp.soldQuantity)
			FROM TimeSaleProduct tsp
			JOIN tsp.timeSale ts
			WHERE tsp.productId IN :productIds
			AND ts.startAt <= :now AND ts.endAt >= :now
		""")
	List<TimeSaleOrderInfo> findInProgressListByProductIds(
		@Param("productIds")
		Collection<Long> productIds,
		@Param("now")
		LocalDateTime now);
}
