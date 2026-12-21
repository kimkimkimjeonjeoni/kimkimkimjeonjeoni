package com.kimkimkimjeonjeoni.domain.claim.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.claim.entity.ClaimItem;

public interface ClaimItemRepository extends JpaRepository<ClaimItem, Long> {
}
