package com.kimkimkimjeonjeoni.common.util;

import com.kimkimkimjeonjeoni.common.security.AuthUser;

import jakarta.servlet.http.HttpServletRequest;
import lombok.experimental.UtilityClass;

// 인기 순위를 셀 때 같은 사람인지 구분하는 값을 만든다
@UtilityClass
public class VisitorKeyUtil {

	// 로그인한 사용자는 역할과 id 로, 비로그인 사용자는 IP 로 구분한다 (id 는 역할마다 따로 매겨져 겹칠 수 있다)
	public String createVisitorKey(AuthUser authUser, HttpServletRequest request) {
		if (authUser == null) {
			return "GUEST:" + request.getRemoteAddr();
		}
		return authUser.getUserRole() + ":" + authUser.getId();
	}
}
