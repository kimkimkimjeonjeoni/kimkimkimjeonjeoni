package com.kimkimkimjeonjeoni.domain.claim.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.claim.entity.Claim;

public interface ClaimRepository extends JpaRepository<Claim, Long> {
}
