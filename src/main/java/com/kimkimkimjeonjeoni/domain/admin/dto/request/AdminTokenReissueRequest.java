package com.kimkimkimjeonjeoni.domain.admin.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class AdminTokenReissueRequest {

	@NotBlank(message = "리프레시 토큰 값은 필수입니다.")
	private String refreshToken;
}
