package com.kimkimkimjeonjeoni.domain.admin.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.kimkimkimjeonjeoni.domain.admin.entity.Admin;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

	Optional<Admin> findByLoginId(String loginId);

	boolean existsByLoginId(String loginId);

	Page<Admin> findAllByStatus(AdminStatus status, Pageable pageable);

	boolean existsByIdAndStatus(Long id, AdminStatus status);
}
