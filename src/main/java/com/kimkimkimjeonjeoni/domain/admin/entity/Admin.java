package com.kimkimkimjeonjeoni.domain.admin.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.DynamicUpdate;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@DynamicUpdate
@Table(name = "admins")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Admin {

	// 최초 SUPER 계정, 활성 SUPER가 항상 한 명은 남도록 다른 관리자가 변경할 수 없음
	private static final Long ROOT_ADMIN_ID = 1L;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, unique = true, length = 15, updatable = false)
	private String loginId;

	@Column(nullable = false)
	private String password;

	@Column(nullable = false, length = 20)
	private String name;

	@Column(nullable = false)
	private String email;

	@Column(nullable = false, length = 13)
	private String phone;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private AdminRole role;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private AdminStatus status;

	@CreatedDate
	@Column(nullable = false, updatable = false)
	private LocalDateTime createdAt;

	@LastModifiedDate
	@Column(nullable = false)
	private LocalDateTime updatedAt;

	@Builder(access = AccessLevel.PRIVATE)
	private Admin(String loginId, String password, String name, String email, String phone, AdminRole role,
		AdminStatus status) {
		this.loginId = loginId;
		this.password = password;
		this.name = name;
		this.email = email;
		this.phone = phone;
		this.role = role;
		this.status = status;
	}

	public static Admin create(String loginId, String password, String name, String email, String phone,
		AdminRole role) {
		return Admin.builder()
			.loginId(loginId)
			.password(password)
			.name(name)
			.email(email)
			.phone(phone)
			.role(role)
			.status(AdminStatus.ACTIVE)
			.build();
	}

	public boolean isRoot() {
		return ROOT_ADMIN_ID.equals(this.id);
	}

	public void updatePassword(String encodedPassword) {
		this.password = encodedPassword;
	}

	public void updateRole(AdminRole newRole) {
		this.role = newRole;
	}

	public void updateStatus(AdminStatus newStatus) {
		this.status = newStatus;
	}
}
