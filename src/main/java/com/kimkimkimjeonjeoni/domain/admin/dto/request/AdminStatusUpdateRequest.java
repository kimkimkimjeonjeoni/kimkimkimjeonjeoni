package com.kimkimkimjeonjeoni.domain.admin.dto.request;

import com.kimkimkimjeonjeoni.domain.admin.enums.AdminStatus;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminStatusUpdateRequest {

	@NotNull(message = "관리자 상태는 필수입니다.")
	private AdminStatus status;

}
