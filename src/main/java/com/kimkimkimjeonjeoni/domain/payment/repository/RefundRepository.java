package com.kimkimkimjeonjeoni.domain.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.payment.entity.Refund;

public interface RefundRepository extends JpaRepository<Refund, Long> {
}
