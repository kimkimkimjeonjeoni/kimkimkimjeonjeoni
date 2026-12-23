package com.kimkimkimjeonjeoni.domain.seller.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.seller.entity.Seller;
import com.kimkimkimjeonjeoni.domain.seller.enums.SellerStatus;

public interface SellerRepository extends JpaRepository<Seller, Long> {

	Page<Seller> findAllByStatus(SellerStatus status, Pageable pageable);
}
