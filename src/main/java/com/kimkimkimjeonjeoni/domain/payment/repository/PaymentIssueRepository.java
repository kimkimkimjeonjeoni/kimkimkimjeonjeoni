package com.kimkimkimjeonjeoni.domain.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;

import jakarta.persistence.LockModeType;

public interface PaymentIssueRepository extends JpaRepository<PaymentIssue, Long> {

	// 같은 작업(멱등 키)의 이슈
	Optional<PaymentIssue> findByIdempotencyKey(String idempotencyKey);

	// 같은 작업의 이슈가 해당 상태인지
	boolean existsByIdempotencyKeyAndStatus(String idempotencyKey, PaymentIssueStatus status);

	// 이 주문에 확인 중인 환불이 있는지
	boolean existsByOrderIdAndTypeAndStatus(Long orderId, PaymentIssueType type, PaymentIssueStatus status);

	boolean existsByOrderIdAndTypeAndStatusAndIdempotencyKeyNot(Long orderId, PaymentIssueType type,
		PaymentIssueStatus status, String idempotencyKey);

	// 이슈 잠금 조회
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT i FROM PaymentIssue i WHERE i.id = :issueId")
	Optional<PaymentIssue> findByIdForUpdate(
		@Param("issueId")
		Long issueId);

	// 이슈의 주문 ID
	@Query("SELECT i.orderId FROM PaymentIssue i WHERE i.id = :issueId")
	Optional<Long> findOrderIdById(
		@Param("issueId")
		Long issueId);

	// 자동 재시도 대상: 이 종류에서 열려 있고 시도 횟수가 남은 이슈
	@Query("""
		SELECT i FROM PaymentIssue i
		WHERE i.type = :type AND i.status = :status AND i.attemptCount < :maxAttempts AND i.id > :afterId
		ORDER BY i.id ASC
		""")
	List<PaymentIssue> findRetryableList(
		@Param("type")
		PaymentIssueType type,
		@Param("status")
		PaymentIssueStatus status,
		@Param("maxAttempts")
		int maxAttempts,
		@Param("afterId")
		long afterId, Limit limit);

	// 관리자 목록
	Page<PaymentIssue> findAllByStatus(PaymentIssueStatus status, Pageable pageable);
}
