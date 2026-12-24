package com.kimkimkimjeonjeoni.domain.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CustomerTokenReissueRequest {

	@NotBlank(message = "refresh token은 필수입니다.")
	private String refreshToken;
}
