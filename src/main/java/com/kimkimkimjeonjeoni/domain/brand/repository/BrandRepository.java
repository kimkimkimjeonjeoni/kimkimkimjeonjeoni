package com.kimkimkimjeonjeoni.domain.brand.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;

public interface BrandRepository extends JpaRepository<Brand, Long> {

	Page<Brand> findAllByDeletedAtIsNull(Pageable pageable);

	Optional<Brand> findByIdAndDeletedAtIsNull(Long id);

	boolean existsByName(String name);

	boolean existsByNameAndDeletedAtIsNull(String name);

	boolean existsBySellerIdAndDeletedAtIsNull(Long sellerId);

	boolean existsBySellerId(Long sellerId);

	Optional<Brand> findBySellerId(Long sellerId);
}
