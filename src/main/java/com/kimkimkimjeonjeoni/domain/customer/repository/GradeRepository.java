package com.kimkimkimjeonjeoni.domain.customer.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;

import jakarta.persistence.LockModeType;

@Repository
public interface GradeRepository extends JpaRepository<Grade, Long> {

	// select * from grades order by min_amount asc
	List<Grade> findAllByOrderByMinAmountAsc();

	// 쿠폰 중복 지급 방지용 잠금
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select g from Grade g order by g.minAmount")
	List<Grade> findAllForUpdate();
}
