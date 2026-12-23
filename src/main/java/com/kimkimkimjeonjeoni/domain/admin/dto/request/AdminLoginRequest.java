package com.kimkimkimjeonjeoni.domain.admin.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminLoginRequest {

	// 속성
	@NotBlank
	private String loginId;

	@NotBlank
	@Size(max = 255)
	private String password;
}
