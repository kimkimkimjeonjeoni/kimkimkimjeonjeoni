package com.kimkimkimjeonjeoni.domain.adminlog.repository;

import java.time.LocalDateTime;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.kimkimkimjeonjeoni.domain.adminlog.entity.AdminLog;
import com.kimkimkimjeonjeoni.domain.adminlog.enums.AdminLogActorRole;

public interface AdminLogRepository extends JpaRepository<AdminLog, Long> {

	// 값이 null인 조건은 건너뛴다. end는 포함하지 않는다(다음 날 0시)
	@Query("""
		select l from AdminLog l
		where (:action is null or l.action = :action)
		and (:actorRole is null or l.actorRole = :actorRole)
		and (:actorId is null or l.actorId = :actorId)
		and (:start is null or l.createdAt >= :start)
		and (:end is null or l.createdAt < :end)
		""")
	Page<AdminLog> search(
		@Param("action")
		String action,
		@Param("actorRole")
		AdminLogActorRole actorRole,
		@Param("actorId")
		Long actorId,
		@Param("start")
		LocalDateTime start,
		@Param("end")
		LocalDateTime end,
		Pageable pageable);
}
