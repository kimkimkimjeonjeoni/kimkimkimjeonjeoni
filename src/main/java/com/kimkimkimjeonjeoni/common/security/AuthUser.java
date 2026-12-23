package com.kimkimkimjeonjeoni.common.security;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;
import com.kimkimkimjeonjeoni.common.enums.UserRole;

public class AuthUser {

	// 속성
	private final Long id;
	private final UserRole userRole;
	private final AdminRole adminRole;

	// 생성자
	public AuthUser(Long id, UserRole userRole, AdminRole adminRole) {
		this.id = id;
		this.userRole = userRole;
		this.adminRole = adminRole;
	}

	// 기능
	public Long getId() {
		return id;
	}

	public UserRole getUserRole() {
		return userRole;
	}

	public AdminRole getAdminRole() {
		return adminRole;
	}
}
