package com.kimkimkimjeonjeoni.domain.timesale.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSaleProduct;

public interface TimeSaleProductRepository extends JpaRepository<TimeSaleProduct, Long> {
}
