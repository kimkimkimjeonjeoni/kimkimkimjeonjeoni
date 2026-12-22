package com.kimkimkimjeonjeoni.domain.timesale.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.timesale.entity.TimeSale;

public interface TimeSaleRepository extends JpaRepository<TimeSale, Long> {
}
