package com.kimkimkimjeonjeoni.domain.admin.dto.request;

import com.kimkimkimjeonjeoni.common.enums.AdminRole;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminRoleUpdateRequest {

	@NotNull(message = "관리자 권한은 필수입니다.")
	private AdminRole role;
}
