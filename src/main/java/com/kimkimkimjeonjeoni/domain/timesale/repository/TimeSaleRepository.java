package com.kimkimkimjeonjeoni.domain.timesale.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;

public interface TimeSaleRepository extends JpaRepository<TimeSale, Long> {

	// startAt <= now AND endAt >= now
	List<TimeSale> findAllByStartAtLessThanEqualAndEndAtGreaterThanEqual(LocalDateTime startAt,
		LocalDateTime endAt);
}
