package com.kimkimkimjeonjeoni.domain.adminlog.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

import com.kimkimkimjeonjeoni.domain.adminlog.enums.AdminLogActorRole;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "admin_logs", indexes = {
	@Index(name = "idx_admin_log_created", columnList = "created_at"),
	@Index(name = "idx_admin_log_actor", columnList = "actor_id, created_at"),
	@Index(name = "idx_admin_log_action", columnList = "action, created_at")})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// actorRole에 따라 admins 또는 sellers의 id (테이블이 둘이라 FK 없이 ID만 저장)
	@Column(nullable = false)
	private Long actorId;

	// 기록 당시 로그인 ID 스냅샷 (계정이 삭제돼도 로그는 남게)
	@Column(nullable = false, length = 30)
	private String actorName;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AdminLogActorRole actorRole;

	@Column(nullable = false, length = 50)
	private String action;

	@Column(length = 30)
	private String targetType;

	private Long targetId;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(length = 10)
	private String httpMethod;

	@Column(length = 255)
	private String requestUri;

	// IPv6 최대 길이 45
	@Column(length = 45)
	private String ip;

	// 실패한 시도도 기록
	@Column(nullable = false)
	private boolean success;

	@Column(columnDefinition = "TEXT")
	private String errorMessage;

	// 로그는 수정하지 않으므로 생성 시각만 저장
	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@Builder(access = AccessLevel.PRIVATE)
	private AdminLog(Long actorId, String actorName, AdminLogActorRole actorRole, String action, String targetType,
		Long targetId, String description, String httpMethod, String requestUri, String ip, boolean success,
		String errorMessage) {
		this.actorId = actorId;
		this.actorName = actorName;
		this.actorRole = actorRole;
		this.action = action;
		this.targetType = targetType;
		this.targetId = targetId;
		this.description = description;
		this.httpMethod = httpMethod;
		this.requestUri = requestUri;
		this.ip = ip;
		this.success = success;
		this.errorMessage = errorMessage;
	}

	public static AdminLog create(Long actorId, String actorName, AdminLogActorRole actorRole, String action,
		String targetType, Long targetId, String description, String httpMethod, String requestUri, String ip,
		boolean success, String errorMessage) {
		return AdminLog.builder()
			.actorId(actorId)
			.actorName(actorName)
			.actorRole(actorRole)
			.action(action)
			.targetType(targetType)
			.targetId(targetId)
			.description(description)
			.httpMethod(httpMethod)
			.requestUri(requestUri)
			.ip(ip)
			.success(success)
			.errorMessage(errorMessage)
			.build();
	}
}
