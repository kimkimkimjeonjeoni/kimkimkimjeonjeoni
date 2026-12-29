package com.kimkimkimjeonjeoni.domain.timesale.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;

public interface TimeSaleProductRepository extends JpaRepository<TimeSaleProduct, Long> {

	// 여러 타임세일의 상품을 한 번에 조회 (WHERE time_sale_id IN (...))
	List<TimeSaleProduct> findAllByTimeSaleIdIn(Collection<Long> timeSaleIds);
}
