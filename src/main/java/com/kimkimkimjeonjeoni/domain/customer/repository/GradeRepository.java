package com.kimkimkimjeonjeoni.domain.customer.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.domain.customer.entity.Grade;

@Repository
public interface GradeRepository extends JpaRepository<Grade, Long> {

	// select * from grades order by min_amount asc
	List<Grade> findAllByOrderByMinAmountAsc();
}
