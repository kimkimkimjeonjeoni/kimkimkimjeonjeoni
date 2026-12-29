package com.kimkimkimjeonjeoni.domain.seller.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.order.entity.OrderItem;
import com.kimkimkimjeonjeoni.domain.seller.repository.dto.SalesOrderItem;

// 셀러 매출 조회 전용: 주문 상품을 읽기만 한다 (저장·삭제 메서드가 없는 Repository)
public interface SellerSalesRepository extends Repository<OrderItem, Long> {

	// 결제가 끝난 주문(paidAt 있음)의 내 브랜드 주문 상품 중 결제 시각이 [start, end) 안인 것
	// 주문 상품과 결제는 연관관계 없이 orderId로만 이어져 있어서 join ... on 으로 묶는다
	@Query("""
		select new com.kimkimkimjeonjeoni.domain.seller.repository.dto.SalesOrderItem(
			p.paidAt, oi.product.unitPrice, oi.quantity, oi.sellerDiscountAmount, oi.refundedQuantity)
		from OrderItem oi
		join Payment p on p.orderId = oi.orderId
		where oi.product.brandId = :brandId
		and p.paidAt >= :start and p.paidAt < :end
		""")
	List<SalesOrderItem> findPaidOrderItemList(
		@Param("brandId")
		Long brandId,
		@Param("start")
		LocalDateTime start,
		@Param("end")
		LocalDateTime end);
}
