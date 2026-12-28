package com.kimkimkimjeonjeoni.domain.adminlog.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.kimkimkimjeonjeoni.domain.adminlog.entity.AdminLog;

public interface AdminLogRepository extends JpaRepository<AdminLog, Long> {
}
