package com.kimkimkimjeonjeoni.domain.payment.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.payment.entity.Refund;

public interface RefundRepository extends JpaRepository<Refund, Long> {

	// 이 결제에서 이미 환불로 기록한 PortOne 취소 건
	@Query("SELECT r.portoneCancelId FROM Refund r WHERE r.paymentId = :paymentId")
	List<String> findPortoneCancelIdListByPaymentId(
		@Param("paymentId")
		Long paymentId);
}
