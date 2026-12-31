package com.kimkimkimjeonjeoni.domain.order.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.order.enums.OrderStatus;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemStatusCount;
import com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemWithOrder;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long>, OrderItemCustomRepository {

	List<OrderItem> findAllByOrderIdOrderByIdAsc(Long orderId);

	Optional<OrderItem> findByIdAndOrderId(Long orderItemId, Long orderId);

	// 브랜드 주문 상품 조회
	@Query("""
			SELECT new com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemWithOrder(oi, o)
			FROM OrderItem oi
			JOIN Order o ON o.id = oi.orderId
			WHERE oi.id = :orderItemId
				AND oi.product.brandId = :brandId
				AND (o.status IN :orderStatuses OR oi.refundedQuantity > 0)
		""")
	Optional<OrderItemWithOrder> findOrderItem(
		@Param("brandId")
		Long brandId,
		@Param("orderItemId")
		Long orderItemId,
		@Param("orderStatuses")
		Collection<OrderStatus> orderStatuses);

	// 브랜드 주문 상품의 상태별 개수
	@Query("""
		SELECT new com.kimkimkimjeonjeoni.domain.order.repository.dto.OrderItemStatusCount(oi.status, COUNT(oi))
		FROM OrderItem oi
		JOIN Order o ON o.id = oi.orderId
		WHERE oi.product.brandId = :brandId
			AND (o.status IN :orderStatuses OR oi.refundedQuantity > 0)
			AND o.createdAt >= :from
			AND o.createdAt < :to
		GROUP BY oi.status
		""")
	List<OrderItemStatusCount> countByStatus(
		@Param("brandId")
		Long brandId,
		@Param("orderStatuses")
		Collection<OrderStatus> orderStatuses,
		@Param("from")
		LocalDateTime from,
		@Param("to")
		LocalDateTime to);

	// 셀러 주문 상품의 주문 ID (브랜드, 결제되 주문)
	@Query("""
		SELECT oi.orderId FROM OrderItem oi
		JOIN Order o ON o.id = oi.orderId
		WHERE oi.id = :orderItemId
			AND oi.product.brandId = :brandId
			AND o.status IN :orderStatuses
		""")
	Optional<Long> findOrderIdOfSellerItem(
		@Param("brandId")
		Long brandId,
		@Param("orderItemId")
		Long orderItemId,
		@Param("orderStatuses")
		Collection<OrderStatus> orderStatuses);

	// 상품 ID List 조회
	@Query("""
			SELECT DISTINCT oi.product.productId
			FROM OrderItem oi
			WHERE oi.orderId = :orderId
		""")
	List<Long> findProductIdListByOrderId(
		@Param("orderId")
		Long orderId);
}
