package com.kimkimkimjeonjeoni.domain.brand.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.brand.entity.Brand;

public interface BrandRepository extends JpaRepository<Brand, Long> {

	Page<Brand> findAllByDeletedAtIsNull(Pageable pageable);

	Optional<Brand> findByIdAndDeletedAtIsNull(Long id);

	boolean existsByNameAndDeletedAtIsNull(String name);

	@Query(value = "SELECT EXISTS(SELECT 1 FROM brand WHERE name = :name)", nativeQuery = true)
	int countByNameIncludingDeleted(
		@Param("name")
		String name);

	boolean existsBySellerIdAndDeletedAtIsNull(Long sellerId);
}
