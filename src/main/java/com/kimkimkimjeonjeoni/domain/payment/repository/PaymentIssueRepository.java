package com.kimkimkimjeonjeoni.domain.payment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.payment.entity.PaymentIssue;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueStatus;
import com.kimkimkimjeonjeoni.domain.payment.enums.PaymentIssueType;

public interface PaymentIssueRepository extends JpaRepository<PaymentIssue, Long> {

	Optional<PaymentIssue> findByPortonePaymentIdAndType(String portonePaymentId, PaymentIssueType type);

	// 재시도 대상 (마지막 ID 다음부터 이어서 조회)
	List<PaymentIssue> findByStatusAndIdGreaterThanOrderByIdAsc(PaymentIssueStatus status, Long afterId, Limit limit);

	// 관리자 목록
	Page<PaymentIssue> findAllByStatus(PaymentIssueStatus status, Pageable pageable);
}
