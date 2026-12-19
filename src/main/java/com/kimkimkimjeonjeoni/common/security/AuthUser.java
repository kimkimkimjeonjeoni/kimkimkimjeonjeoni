package com.kimkimkimjeonjeoni.common.security;

import com.kimkimkimjeonjeoni.common.enums.UserRole;

public class AuthUser {

	// 속성
	private final Long id;
	private final UserRole userRole;

	// 생성자
	public AuthUser(Long id, UserRole userRole) {
		this.id = id;
		this.userRole = userRole;
	}

	// 기능
	public Long getId() {
		return id;
	}

	public UserRole getUserRole() {
		return userRole;
	}
}
